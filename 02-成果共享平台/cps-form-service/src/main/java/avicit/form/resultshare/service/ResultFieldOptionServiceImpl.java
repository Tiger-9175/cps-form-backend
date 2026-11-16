package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dto.ResultFieldOptionCreateRequest;
import avicit.form.resultshare.dto.ResultFieldOptionResponse;
import avicit.form.resultshare.dto.ResultFieldOptionUpdateRequest;
import avicit.form.resultshare.dao.ResultFieldOptionDao;
import avicit.form.resultshare.entity.ResultFieldOption;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * {@link IResultFieldOptionService} 实现。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Service
public class ResultFieldOptionServiceImpl
        extends BaseServiceImpl<ResultFieldOptionDao, ResultFieldOption>
        implements IResultFieldOptionService {

    private static final Comparator<ResultFieldOption> OPTION_COMPARATOR =
            new Comparator<ResultFieldOption>() {
                @Override
                public int compare(ResultFieldOption a, ResultFieldOption b) {
                    long sa = a.getSortNo() == null ? Long.MAX_VALUE : a.getSortNo();
                    long sb = b.getSortNo() == null ? Long.MAX_VALUE : b.getSortNo();
                    if (sa != sb) {
                        return Long.compare(sa, sb);
                    }
                    long ia = a.getId() == null ? Long.MAX_VALUE : a.getId();
                    long ib = b.getId() == null ? Long.MAX_VALUE : b.getId();
                    return Long.compare(ia, ib);
                }
            };

    @Override
    @Transactional(readOnly = true)
    public List<ResultFieldOptionResponse> options(Long fieldDefId) {
        List<ResultFieldOption> opts = new ArrayList<ResultFieldOption>();
        for (ResultFieldOption o : baseMapper.selectList()) {
            if (fieldDefId == null || fieldDefId.equals(o.getFieldId())) {
                if ("ENABLED".equalsIgnoreCase(o.getStatus())) {
                    opts.add(o);
                }
            }
        }
        Collections.sort(opts, OPTION_COMPARATOR);
        List<ResultFieldOptionResponse> out = new ArrayList<ResultFieldOptionResponse>(opts.size());
        for (ResultFieldOption o : opts) {
            out.add(ResultFieldOptionResponse.from(o));
        }
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ResultFieldOptionCreateRequest request) {
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (request.getFieldId() == null) {
            throw new ResultShareException("归属字段不能为空");
        }
        if (isBlank(request.getOptionValue())) {
            throw new ResultShareException("选项值不能为空");
        }
        if (existsValue(request.getFieldId(), request.getOptionValue().trim(), null)) {
            throw new ResultShareException("选项值已存在: " + request.getOptionValue());
        }
        ResultFieldOption e = request.toEntity();
        e.setOptionValue(request.getOptionValue().trim());
        if (isBlank(e.getStatus())) {
            e.setStatus("ENABLED");
        }
        baseMapper.insert(e);
        return e.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(Long id, ResultFieldOptionUpdateRequest request) {
        ResultFieldOption exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("选项不存在: " + id);
        }
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (request.getOptionValue() != null) {
            if (isBlank(request.getOptionValue())) {
                throw new ResultShareException("选项值不能为空");
            }
            if (existsValue(exist.getFieldId(), request.getOptionValue().trim(), id)) {
                throw new ResultShareException("选项值已存在: " + request.getOptionValue());
            }
            exist.setOptionValue(request.getOptionValue().trim());
        }
        if (request.getOptionLabel() != null) {
            exist.setOptionLabel(request.getOptionLabel());
        }
        if (request.getSortNo() != null) {
            exist.setSortNo(request.getSortNo());
        }
        if (request.getStatus() != null) {
            exist.setStatus(request.getStatus());
        }
        return baseMapper.updateById(exist) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ResultFieldOption exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("选项不存在: " + id);
        }
        return baseMapper.deleteById(id) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsValue(Long fieldDefId, String optionValue, Long excludeId) {
        if (fieldDefId == null || isBlank(optionValue)) {
            return false;
        }
        String target = optionValue.trim();
        for (ResultFieldOption o : baseMapper.selectList()) {
            if (!fieldDefId.equals(o.getFieldId())) {
                continue;
            }
            if (excludeId != null && excludeId.equals(o.getId())) {
                continue;
            }
            if (target.equals(o.getOptionValue())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
