package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.dto.FieldTypeEnum;
import avicit.form.resultshare.dto.RecordImportResult;
import avicit.form.resultshare.dto.ResultRecordCreateRequest;
import avicit.form.resultshare.dto.ResultRecordResponse;
import avicit.form.resultshare.dao.ResultRecordDao;
import avicit.form.resultshare.entity.ResultFieldDef;
import avicit.form.resultshare.entity.ResultRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.baomidou.dynamic.datasource.annotation.DS;

/**
 * 成果批量导入编排器（09 设计 §3.3，T-R2，决策 D5/U2「按行容忍」）。
 *
 * <p>本方法<b>不加</b> {@code @Transactional}：循环内跨 bean 调用
 * {@link IResultRecordService#create}（自带 {@code @Transactional(rollbackFor=Exception.class)}），
 * 经 Spring 代理每行独立事务 —— 坏行回滚自身并记录进结果，好行已提交保留。</p>
 *
 * <p>导入状态固定 {@code DRAFT}（决策 U5）；成功主键抽样前 20 条防响应过大。</p>
 *
 * <p>名称查重（用户拍板）：解析后按分类预查 {@code RS_RECORD}（{@code CATEGORY_ID + DEL_FLAG='0'}）
 * 的 {@code RESULT_NAME} 集合，命中名称的行直接标 fail（原因含「成果名称已存在」与行号），不入库；
 * 批内成功行同样占用名称（同文件同名两行 → 第二行 fail）。查重范围 = <b>分类内</b>；
 * 该闸仅作用于批量链路，<b>不改动</b> {@code create()} 通用行为（避免影响单条新增等既有调用方）。</p>
 *
 * @author resultshare Team
 * @since 2026-09-29
 */
@Service
@DS("lcqd")
public class ResultRecordImportService {

    /** 成功主键抽样上限 */
    private static final int CREATED_IDS_SAMPLE = 20;

    /** 成果名称字段的识别后缀（与 create() 的冗余列推导 pickBySuffix「名称」一致） */
    private static final String NAME_SUFFIX = "名称";

    @Autowired
    private IResultRecordService recordService;

    @Autowired
    private ResultImportParser parser;

    @Autowired
    private ResultRecordDao recordDao;

    /**
     * 解析并逐行导入（对应类图 {@code +importRows(...)}，实体落位取 MultipartFile 直传）。
     *
     * @param categoryId 目标分类（控制器已预检存在 / CAN_HOLD_DATA=1）
     * @param file       上传的 .xlsx
     * @param defs       当前分类启用字段定义
     * @return 逐行结果（total / success / fail / errors / createdIds）
     * @throws ResultShareException 文件级错误（由解析器整体拒绝时抛出）
     */
    public RecordImportResult importRows(Long categoryId, MultipartFile file, List<ResultFieldDef> defs) {
        ResultImportParser.ParseOutcome outcome;
        InputStream in = null;
        try {
            in = file.getInputStream();
            outcome = parser.parse(in, defs);
        } catch (IOException e) {
            throw new ResultShareException("读取上传文件失败: " + e.getMessage());
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignore) {
                    // 关闭失败不影响结果
                }
            }
        }

        RecordImportResult result = new RecordImportResult();
        result.setTotal(outcome.getTotalRows());
        result.getErrors().addAll(outcome.getErrors());

        // ===== 分类内成果名称查重（预查一次；可变集合同时承接批内成功行占名） =====
        ResultFieldDef nameDef = resolveNameField(defs);
        Set<String> knownNames = nameDef == null
                ? Collections.<String>emptySet()
                : loadExistingNames(categoryId);

        for (ResultImportParser.ParsedRow row : outcome.getRows()) {
            String name = nameDef == null ? null
                    : trimToNull(row.getValues().get(nameDef.getFieldKey()));
            if (name != null && knownNames.contains(name)) {
                result.addError(row.getRowNo(), nameDef.getFieldName(), "成果名称已存在: " + name);
                continue;
            }
            ResultRecordCreateRequest request = new ResultRecordCreateRequest();
            request.setCategoryId(categoryId);
            request.setStatus("DRAFT");
            request.setValues(row.getValues());
            try {
                ResultRecordResponse created = recordService.create(request);
                result.setSuccess(result.getSuccess() + 1);
                if (name != null) {
                    knownNames.add(name);
                }
                if (created != null && created.getId() != null
                        && result.getCreatedIds().size() < CREATED_IDS_SAMPLE) {
                    result.getCreatedIds().add(created.getId());
                }
            } catch (ResultShareException e) {
                result.addError(row.getRowNo(), null, e.getMessage());
            } catch (Exception e) {
                // 非业务异常（约束冲突等）同样按行容忍，不中断整批
                result.addError(row.getRowNo(), null, "导入失败: " + e.getMessage());
            }
        }
        result.setFail(result.getTotal() - result.getSuccess());
        return result;
    }

    /**
     * 定位"成果名称"字段定义：与 {@code ResultRecordServiceImpl#deriveRedundant} 的
     * {@code pickBySuffix(defs, values, "名称")} 同规则 —— 取第一个名称以「名称」结尾的非附件字段。
     *
     * @param defs 当前分类启用字段定义（按 sortNo）
     * @return 名称字段定义；该分类无「名称」后缀字段时返回 null（跳过查重）
     */
    private ResultFieldDef resolveNameField(List<ResultFieldDef> defs) {
        for (ResultFieldDef d : defs) {
            if (d == null || isAttachment(d)) {
                continue;
            }
            if (d.getFieldName() != null && d.getFieldName().endsWith(NAME_SUFFIX)) {
                return d;
            }
        }
        return null;
    }

    /**
     * 预查该分类下未删除记录的成果名称集合（{@code DEL_FLAG='0'}，即回收站中的同名不阻塞再导入）。
     *
     * @param categoryId 分类主键
     * @return 名称集合（已 trim，去除空值）
     */
    private Set<String> loadExistingNames(Long categoryId) {
        Set<String> names = new HashSet<String>();
        for (ResultRecord r : recordDao.selectList()) {
            if (r == null || !categoryId.equals(r.getCategoryId()) || "1".equals(r.getDelFlag())) {
                continue;
            }
            String n = r.getResultName();
            if (n != null && !n.trim().isEmpty()) {
                names.add(n.trim());
            }
        }
        return names;
    }

    private static boolean isAttachment(ResultFieldDef def) {
        return def.getFieldType() != null && FieldTypeEnum.isValid(def.getFieldType())
                && FieldTypeEnum.of(def.getFieldType()).isAttachment();
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
