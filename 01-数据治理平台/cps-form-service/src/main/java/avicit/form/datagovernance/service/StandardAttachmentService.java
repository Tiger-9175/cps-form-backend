package avicit.form.datagovernance.service;

import avicit.form.datagovernance.common.DataGovernanceException;
import avicit.form.datagovernance.common.PageResult;
import avicit.form.datagovernance.dao.StandardAttachmentDao;
import avicit.form.datagovernance.entity.DataStandardItem;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 标准文档附件服务
 *
 * @author datagovernance Team
 * @since 2026-07-22
 */
@Service
@DS("lcqd")
public class StandardAttachmentService {

    private static final Logger log = LoggerFactory.getLogger(StandardAttachmentService.class);

    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private StandardAttachmentDao attachmentDao;

    @Autowired
    private DocumentParserService documentParserService;

    @Autowired
    private IDataStandardItemService itemService;

    /**
     * 分页查询附件（不含BLOB）
     */
    public PageResult<Map<String, Object>> getAttachmentPage(Map<String, Object> pageQuery) {
        String keyword = (String) pageQuery.get("keyword");
        String parseStatus = (String) pageQuery.get("parseStatus");
        int pageNum = pageQuery.get("pageNum") != null ? Integer.parseInt(pageQuery.get("pageNum").toString()) : 1;
        int pageSize = pageQuery.get("pageSize") != null ? Integer.parseInt(pageQuery.get("pageSize").toString()) : 20;
        int offset = (pageNum - 1) * pageSize;

        List<Map<String, Object>> list = attachmentDao.selectByPage(keyword, parseStatus, offset, pageSize);
        int total = attachmentDao.countByPage(keyword, parseStatus);

        return new PageResult<>(list, total, pageNum, pageSize);
    }

    /**
     * 查询附件详情（含解析结果，不含BLOB）
     */
    public Map<String, Object> getAttachmentDetail(Long id) {
        log.debug("查询附件详情, id={}", id);
        return attachmentDao.selectById(id);
    }

    /**
     * 获取文件BLOB（用于下载）
     *
     * <p>将 Oracle 驱动返回的 BLOB/CLOB 读取为可序列化的 base64 字符串与文本，
     * 避免直接序列化 oracle.sql.BLOB/CLOB 对象导致 Jackson 循环引用异常。</p>
     */
    public Map<String, Object> getAttachmentBlob(Long id) {
        Map<String, Object> raw = attachmentDao.selectBlobById(id);
        if (raw == null) {
            return null;
        }
        Map<String, Object> result = new HashMap<>();
        result.put("id", raw.get("ID"));
        result.put("fileName", raw.get("FILE_NAME"));
        result.put("fileType", raw.get("FILE_TYPE"));
        result.put("fileBlob", readBlobAsBase64(raw.get("FILE_BLOB")));
        result.put("parseResult", readClobAsString(raw.get("PARSE_RESULT")));
        return result;
    }

    private String readBlobAsBase64(Object blob) {
        if (blob == null) {
            return null;
        }
        try {
            byte[] bytes;
            if (blob instanceof byte[]) {
                bytes = (byte[]) blob;
            } else if (blob instanceof java.sql.Blob) {
                java.sql.Blob b = (java.sql.Blob) blob;
                bytes = b.getBytes(1, (int) b.length());
            } else {
                return String.valueOf(blob);
            }
            return java.util.Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            log.warn("读取附件BLOB失败: {}", e.getMessage());
            return null;
        }
    }

    private String readClobAsString(Object clob) {
        if (clob == null) {
            return null;
        }
        if (clob instanceof String) {
            return (String) clob;
        }
        try {
            if (clob instanceof java.sql.Clob) {
                java.sql.Clob c = (java.sql.Clob) clob;
                return c.getSubString(1, (int) c.length());
            }
        } catch (Exception e) {
            log.warn("读取附件CLOB失败: {}", e.getMessage());
        }
        return String.valueOf(clob);
    }

    /**
     * 上传附件
     */
    public void uploadAttachment(Map<String, Object> attachmentData) {
        log.info("上传标准文档附件, fileName={}", attachmentData.get("fileName"));
        attachmentDao.insert(attachmentData);
    }

    /**
     * 更新AI解析结果
     */
    public void updateParseResult(Long id, String parseStatus, String parseResult) {
        log.info("更新AI解析结果, id={}, parseStatus={}", id, parseStatus);
        attachmentDao.updateParseResult(id, parseStatus, parseResult);
    }

    /**
     * 关联标准条目
     */
    public void updateItemId(Long id, Long itemId) {
        log.info("关联标准条目, attachmentId={}, itemId={}", id, itemId);
        attachmentDao.updateItemId(id, itemId);
    }

    /**
     * 删除附件
     */
    public void deleteAttachment(Long id) {
        log.info("删除附件, id={}", id);
        attachmentDao.delete(id);
    }

    /**
     * 触发 AI 文档解析（异步）
     *
     * <p>调用后立即返回，解析在后台执行。解析完成后 PARSE_STATUS 变为 PARSED 或 FAILED，
     * PARSE_RESULT 中存储解析出的标准条目 JSON 数组。</p>
     *
     * @param id 附件 ID
     * @return 当前解析状态
     */
    public String triggerParse(Long id) {
        log.info("触发文档解析, attachmentId={}", id);

        // 检查附件是否存在
        Map<String, Object> attachment = attachmentDao.selectById(id);
        if (attachment == null) {
            throw new DataGovernanceException("附件不存在: id=" + id);
        }

        String currentStatus = (String) attachment.get("PARSE_STATUS");
        if ("PARSING".equals(currentStatus)) {
            log.info("文档正在解析中，跳过重复触发, attachmentId={}", id);
            return "PARSING";
        }

        // 异步触发解析
        documentParserService.parseAsync(id);
        return "PARSING";
    }

    /**
     * 确认解析结果，将选中的条目导入为标准条目
     *
     * <p>将用户确认的标准条目写入 DATA_STANDARD_ITEM 表。</p>
     *
     * @param attachmentId 附件 ID
     * @param confirmedItems 用户确认的条目列表（来自前端评审后的 JSON）
     * @param catalogId 归属的标准目录 ID
     * @param createdBy 创建人
     * @return 导入的条目数量
     */
    public int confirmParseItems(Long attachmentId, List<Map<String, Object>> confirmedItems,
                                  Long catalogId, String createdBy) {
        log.info("确认解析结果, attachmentId={}, catalogId={}, itemCount={}",
                attachmentId, catalogId, confirmedItems.size());

        int imported = 0;
        for (Map<String, Object> item : confirmedItems) {
            // 构造 DataStandardItem 实体（P2-2：替代原 Map itemData）
            DataStandardItem entity = new DataStandardItem();
            entity.setCatalogId(catalogId);
            entity.setItemCode((String) item.getOrDefault("itemCode",
                    "DOC_" + attachmentId + "_" + (imported + 1)));
            entity.setItemName((String) item.getOrDefault("itemName", ""));

            // AI 的 itemType 映射到 STANDARD_TYPE
            String aiType = (String) item.getOrDefault("itemType", "DATA_ELEMENT");
            entity.setStandardType(mapStandardType(aiType));

            // 数据类型 → VALUE_TYPE
            entity.setValueType((String) item.getOrDefault("valueType", null));

            // 描述
            entity.setDescription((String) item.getOrDefault("description", ""));

            // 示例
            entity.setExamples((String) item.getOrDefault("examples", null));

            // 值域/枚举 → ENUM_VALUES，默认值 → STANDARD_VALUE
            entity.setEnumValues((String) item.getOrDefault("enumValues", null));
            entity.setStandardValue((String) item.getOrDefault("standardValue", null));

            // 正则/AI规则 → REGEX_PATTERN，业务规则 → 描述追加
            entity.setRegexPattern((String) item.getOrDefault("regexPattern", null));
            // minValue/maxValue 保持 null（未从 AI 解析结果获取）

            // 严重程度：从 isNullable 推断
            String nullable = (String) item.getOrDefault("isNullable", "Y");
            entity.setSeverity("N".equalsIgnoreCase(nullable) ? "MANDATORY" : "RECOMMENDED");

            // 溯源
            entity.setSourceDocId(attachmentId);
            entity.setSourceSection((String) item.getOrDefault("sourceSection", ""));
            entity.setSourceQuote((String) item.getOrDefault("sourceQuote", null));

            // 状态与版本
            entity.setStatus("DRAFT");
            // version 字段为 Integer，原 Map 中存字符串 "1.0" 由 XML jdbcType 兼容；Entity 用 Integer 时保持 1
            entity.setVersion(1);
            entity.setCreateBy(createdBy);
            entity.setUpdateBy(createdBy);

            try {
                itemService.addItem(entity);
                imported++;
            } catch (Exception e) {
                log.warn("导入标准条目失败: itemCode={}, error={}",
                        entity.getItemCode(), e.getMessage());
            }
        }

        log.info("确认导入完成, attachmentId={}, imported={}/{}",
                attachmentId, imported, confirmedItems.size());
        return imported;
    }

    /**
     * 将 AI 识别的条目类型映射为系统 STANDARD_TYPE
     */
    private String mapStandardType(String aiType) {
        if (aiType == null) return "NAMING";
        switch (aiType.toUpperCase()) {
            case "DATA_ELEMENT": return "NAMING";
            case "DATA_TYPE":    return "FORMAT";
            case "VALUE_DOMAIN": return "ENUM";
            case "BUSINESS_RULE":return "RULE";
            case "CODE_SET":     return "CODE";
            default:             return "NAMING";
        }
    }

    /**
     * 获取解析结果（反序列化为 JSON 列表）
     *
     * @param parseResultJson PARSE_RESULT 字段的 JSON 字符串
     * @return 解析结果列表
     */
    public List<Map<String, Object>> getParsedItems(String parseResultJson) {
        try {
            if (parseResultJson == null || parseResultJson.isEmpty()) {
                return Collections.emptyList();
            }
            return JSON.readValue(parseResultJson,
                    new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            log.warn("解析结果反序列化失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
