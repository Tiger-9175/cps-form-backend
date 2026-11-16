package avicit.form.datagovernance.service;

import avicit.form.datagovernance.dao.StandardAttachmentDao;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 文档解析服务——标准制度文档自动解析为结构化标准条目
 *
 * <p>三层流水线：</p>
 * <ol>
 *   <li>Tika 文本提取：从 PDF/DOCX 中提取纯文本（Solr Cell 内嵌 Tika 1.17）</li>
 *   <li>DeepSeek 结构化：LLM 将文本转为标准条目 JSON</li>
 *   <li>结果存储：写入 PARSE_RESULT 字段，供人工确认</li>
 * </ol>
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Service
@DS("lcqd")
public class DocumentParserService {

    private static final Logger log = LoggerFactory.getLogger(DocumentParserService.class);

    /** Tika 实例（线程安全，复用） */
    private static final Tika TIKA = new Tika();

    private static final ObjectMapper JSON = new ObjectMapper();

    /** 单次解析最大字符数（超出则截断，避免 Token 超限） */
    private static final int MAX_TEXT_LENGTH = 8000;

    @Autowired
    private StandardAttachmentDao attachmentDao;

    @Autowired(required = false)
    private DeepSeekService deepSeekService;

    /** 文档解析专用 Prompt 温度 */
    @Value("${deepseek.temperature:0.3}")
    private double temperature;

    /**
     * 异步触发文档解析
     *
     * <p>调用后立即返回，后台执行：Tika 提取→DeepSeek 结构化→写入数据库。</p>
     *
     * @param attachmentId 附件 ID
     */
    @Async
    public void parseAsync(Long attachmentId) {
        log.info("开始异步解析文档, attachmentId={}", attachmentId);

        try {
            // 1. 检查 AI 服务是否可用
            if (deepSeekService == null || !deepSeekService.isServiceAvailable()) {
                log.warn("DeepSeek 服务未配置，无法解析文档 attachmentId={}", attachmentId);
                attachmentDao.updateParseResult(attachmentId, "FAILED",
                        "[{\"error\":\"AI服务未配置，请设置 deepseek.api.url\"}]");
                return;
            }

            // 2. 标记为解析中
            attachmentDao.updateParseResult(attachmentId, "PARSING", null);

            // 3. 读取文件 BLOB
            Map<String, Object> blobData = attachmentDao.selectBlobById(attachmentId);
            if (blobData == null || blobData.get("FILE_BLOB") == null) {
                log.warn("附件 BLOB 为空, attachmentId={}", attachmentId);
                attachmentDao.updateParseResult(attachmentId, "FAILED",
                        "[{\"error\":\"文件内容为空\"}]");
                return;
            }

            byte[] fileBytes = (byte[]) blobData.get("FILE_BLOB");
            String fileType = (String) blobData.get("FILE_TYPE");

            // 4. Tika 文本提取
            String extractedText = extractText(fileBytes, fileType);
            log.info("Tika 文本提取完成, attachmentId={}, textLength={}", attachmentId, extractedText.length());

            if (extractedText.isEmpty()) {
                attachmentDao.updateParseResult(attachmentId, "FAILED",
                        "[{\"error\":\"未能从文档中提取到文本内容\"}]");
                return;
            }

            // 5. 截断超长文本
            if (extractedText.length() > MAX_TEXT_LENGTH) {
                log.info("文档文本过长，截断至 {} 字符, attachmentId={}", MAX_TEXT_LENGTH, attachmentId);
                extractedText = extractedText.substring(0, MAX_TEXT_LENGTH);
            }

            // 6. DeepSeek 结构化
            String prompt = buildParsePrompt(extractedText, fileType);
            String aiResponse = deepSeekService.callChatCompletion(prompt);
            log.info("DeepSeek 响应完成, attachmentId={}, responseLength={}", attachmentId,
                    aiResponse != null ? aiResponse.length() : 0);

            // 7. 解析 AI 响应，提取 JSON
            List<Map<String, Object>> parsedItems = extractJsonArray(aiResponse);
            String resultJson = JSON.writeValueAsString(parsedItems);

            // 8. 写入解析结果
            attachmentDao.updateParseResult(attachmentId, "PARSED", resultJson);
            log.info("文档解析完成, attachmentId={}, parsedItems={}", attachmentId, parsedItems.size());

        } catch (Exception e) {
            log.error("文档解析异常, attachmentId={}", attachmentId, e);
            try {
                String errorJson = JSON.writeValueAsString(
                        Collections.singletonList(Collections.singletonMap("error", "解析异常: " + e.getMessage())));
                attachmentDao.updateParseResult(attachmentId, "FAILED", errorJson);
            } catch (Exception ex) {
                log.error("写入异常状态失败, attachmentId={}", attachmentId, ex);
            }
        }
    }

    /**
     * 使用 Tika 从文件字节流中提取文本
     *
     * @param fileBytes 文件字节数组
     * @param fileType  文件类型（PDF/DOCX）
     * @return 提取的纯文本
     */
    public String extractText(byte[] fileBytes, String fileType) {
        try (ByteArrayInputStream in = new ByteArrayInputStream(fileBytes)) {
            return TIKA.parseToString(in);
        } catch (Exception e) {
            log.error("Tika 文本提取失败, fileType={}", fileType, e);
            return "";
        }
    }

    /**
     * 构建标准文档解析 Prompt
     *
     * <p>要求 DeepSeek 输出严格的 JSON 数组，字段对齐 DATA_STANDARD_ITEM 表结构。</p>
     *
     * @param documentText 文档纯文本
     * @param fileType     文件类型（仅用于提示）
     * @return 完整的 Prompt
     */
    private String buildParsePrompt(String documentText, String fileType) {
        return "你是一个数据治理专家。请从以下数据标准制度文档中提取所有数据标准条目，输出严格的JSON数组。\n\n" +
               "## 输出格式要求\n" +
               "每个条目是一个JSON对象，包含以下字段（缺失字段不输出或留空，不要编造）：\n" +
               "- itemCode: 标准编码（从文档提取，如无则用 section+序号 推断）\n" +
               "- itemName: 标准名称（必填）\n" +
               "- itemType: 条目类型（DATA_ELEMENT=数据元/命名规范, DATA_TYPE=数据类型/格式规范, VALUE_DOMAIN=值域/代码集, BUSINESS_RULE=业务规则）\n" +
               "- description: 详细描述（必填）\n" +
               "- valueType: 值类型（STRING/NUMBER/DATE/DATETIME/BOOLEAN）\n" +
               "- standardValue: 标准值/默认值（如枚举的标准代码）\n" +
               "- enumValues: 枚举值列表描述（如\"0=否,1=是\"）\n" +
               "- regexPattern: 正则表达式/格式规则\n" +
               "- isNullable: 是否可为空（Y/N）\n" +
               "- examples: 示例值\n" +
               "- sourceSection: 原文所在章节标题（如\"第三章 字段规范\"）\n" +
               "- sourceQuote: 原文引用片段\n\n" +
               "## 重要规则\n" +
               "1. 只输出JSON数组，不要输出任何解释、前言、总结或markdown代码块标记\n" +
               "2. 文档中每个独立的数据项都应作为独立条目\n" +
               "3. 如果文档中的表格定义了多个字段，每个字段作为独立条目\n" +
               "4. valueType 从类型描述中推断：如 VARCHAR2→STRING, NUMBER→NUMBER, DATE→DATE\n" +
               "5. 枚举值列表写入 enumValues，格式为\"值1含意1, 值2含意2\"\n" +
               "6. 缺失的信息字段不要编造，留空字符串或不输出该字段\n" +
               "7. 输出JSON必须严格合法，不要有尾随逗号\n\n" +
               "## 待解析文档内容\n" +
               "```\n" + documentText + "\n```\n\n" +
               "请直接输出JSON数组:";
    }

    /**
     * 从 AI 响应文本中提取 JSON 数组
     *
     * <p>处理 DeepSeek 可能返回的多种格式：纯JSON、markdown代码块包裹、带前言/后记。</p>
     *
     * @param aiResponse DeepSeek 原始响应
     * @return 解析后的标准条目列表
     */
    List<Map<String, Object>> extractJsonArray(String aiResponse) {
        if (aiResponse == null || aiResponse.trim().isEmpty()) {
            return Collections.emptyList();
        }

        try {
            // 策略1: 直接解析
            String trimmed = aiResponse.trim();
            if (trimmed.startsWith("[")) {
                return JSON.readValue(trimmed, new TypeReference<List<Map<String, Object>>>() {});
            }

            // 策略2: 从 markdown 代码块提取
            int start = trimmed.indexOf("```json");
            if (start == -1) start = trimmed.indexOf("```");
            if (start >= 0) {
                start = trimmed.indexOf("\n", start) + 1;
                int end = trimmed.indexOf("```", start);
                if (end > start) {
                    String jsonBlock = trimmed.substring(start, end).trim();
                    if (jsonBlock.startsWith("[")) {
                        return JSON.readValue(jsonBlock,
                                new TypeReference<List<Map<String, Object>>>() {});
                    }
                }
            }

            // 策略3: 查找 JSON 数组边界
            int bracketStart = trimmed.indexOf('[');
            int bracketEnd = trimmed.lastIndexOf(']');
            if (bracketStart >= 0 && bracketEnd > bracketStart) {
                String jsonFragment = trimmed.substring(bracketStart, bracketEnd + 1);
                return JSON.readValue(jsonFragment,
                        new TypeReference<List<Map<String, Object>>>() {});
            }

        } catch (Exception e) {
            log.warn("解析 AI 响应 JSON 失败: {}", e.getMessage());
            log.debug("原始响应片段: {}",
                    aiResponse.length() > 300 ? aiResponse.substring(0, 300) : aiResponse);
        }

        // 降级：将整个原始响应包装为单条错误记录
        List<Map<String, Object>> fallback = new ArrayList<>();
        Map<String, Object> errorMap = new HashMap<>();
        errorMap.put("error", "AI响应JSON解析失败");
        errorMap.put("rawResponse", aiResponse.length() > 2000
                ? aiResponse.substring(0, 2000) + "...(截断)"
                : aiResponse);
        fallback.add(errorMap);
        return fallback;
    }
}
