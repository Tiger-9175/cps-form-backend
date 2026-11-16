package avicit.form.resultshare.service;

import avicit.form.resultshare.common.ResultShareException;
import avicit.form.resultshare.common.base.BaseServiceImpl;
import avicit.form.resultshare.dto.ResultDictCreateRequest;
import avicit.form.resultshare.dto.ResultDictItemCreateRequest;
import avicit.form.resultshare.dto.ResultDictItemResponse;
import avicit.form.resultshare.dto.ResultDictResponse;
import avicit.form.resultshare.dto.ResultDictUpdateRequest;
import avicit.form.resultshare.dao.ResultDictDao;
import avicit.form.resultshare.dao.ResultDictItemDao;
import avicit.form.resultshare.entity.ResultDict;
import avicit.form.resultshare.entity.ResultDictItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * {@link IResultDictService} 实现。
 *
 * @author resultshare Team
 * @since 2026-09-23
 */
@Service
public class ResultDictServiceImpl
        extends BaseServiceImpl<ResultDictDao, ResultDict>
        implements IResultDictService {

    private static final Comparator<ResultDictItem> ITEM_COMPARATOR =
            new Comparator<ResultDictItem>() {
                @Override
                public int compare(ResultDictItem a, ResultDictItem b) {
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

    @Autowired
    private ResultDictItemDao dictItemDao;

    @Override
    @Transactional(readOnly = true)
    public List<ResultDictResponse> listAll() {
        List<ResultDict> all = baseMapper.selectList();
        List<ResultDictResponse> out = new ArrayList<ResultDictResponse>(all.size());
        for (ResultDict d : all) {
            out.add(ResultDictResponse.from(d));
        }
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public ResultDictResponse detail(Long id) {
        return ResultDictResponse.from(baseMapper.selectById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public ResultDictResponse getByCode(String dictCode) {
        if (isBlank(dictCode)) {
            return null;
        }
        String target = dictCode.trim();
        for (ResultDict d : baseMapper.selectList()) {
            if (target.equalsIgnoreCase(d.getDictCode())) {
                return ResultDictResponse.from(d);
            }
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ResultDictCreateRequest request) {
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (isBlank(request.getDictCode())) {
            throw new ResultShareException("字典编码不能为空");
        }
        if (isBlank(request.getDictName())) {
            throw new ResultShareException("字典名称不能为空");
        }
        if (getByCode(request.getDictCode()) != null) {
            throw new ResultShareException("字典编码已存在: " + request.getDictCode());
        }
        ResultDict e = request.toEntity();
        e.setDictCode(request.getDictCode().trim());
        if (isBlank(e.getStatus())) {
            e.setStatus("ENABLED");
        }
        baseMapper.insert(e);
        return e.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean update(Long id, ResultDictUpdateRequest request) {
        ResultDict exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("字典不存在: " + id);
        }
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (request.getDictName() != null) {
            exist.setDictName(request.getDictName());
        }
        if (request.getRemark() != null) {
            exist.setRemark(request.getRemark());
        }
        if (request.getStatus() != null) {
            exist.setStatus(request.getStatus());
        }
        return baseMapper.updateById(exist) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long id) {
        ResultDict exist = baseMapper.selectById(id);
        if (exist == null) {
            throw new ResultShareException("字典不存在: " + id);
        }
        if (hasItems(exist.getDictCode())) {
            throw new ResultShareException("字典存在字典项，不可删除");
        }
        return baseMapper.deleteById(id) > 0;
    }

    private boolean hasItems(String dictCode) {
        if (dictCode == null) {
            return false;
        }
        for (ResultDictItem item : dictItemDao.selectList()) {
            if (dictCode.equalsIgnoreCase(item.getDictCode())) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultDictItemResponse> listByCode(String dictCode) {
        List<ResultDictItem> items = new ArrayList<ResultDictItem>();
        if (isBlank(dictCode)) {
            return new ArrayList<ResultDictItemResponse>();
        }
        String target = dictCode.trim();
        for (ResultDictItem item : dictItemDao.selectList()) {
            if (!target.equalsIgnoreCase(item.getDictCode())) {
                continue;
            }
            if ("ENABLED".equalsIgnoreCase(item.getStatus())) {
                items.add(item);
            }
        }
        Collections.sort(items, ITEM_COMPARATOR);
        List<ResultDictItemResponse> out = new ArrayList<ResultDictItemResponse>(items.size());
        for (ResultDictItem item : items) {
            out.add(ResultDictItemResponse.from(item));
        }
        return out;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteItem(Long id) {
        ResultDictItem item = dictItemDao.selectById(id);
        if (item == null) {
            throw new ResultShareException("记录不存在");
        }
        return dictItemDao.deleteById(id) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createItem(ResultDictItemCreateRequest request) {
        if (request == null) {
            throw new ResultShareException("请求不能为空");
        }
        if (isBlank(request.getDictCode())) {
            throw new ResultShareException("字典编码不能为空");
        }
        if (isBlank(request.getItemValue())) {
            throw new ResultShareException("选项值不能为空");
        }
        ResultDictItem item = request.toEntity();
        item.setDictCode(request.getDictCode().trim());
        item.setItemValue(request.getItemValue().trim());
        if (isBlank(item.getStatus())) {
            item.setStatus("ENABLED");
        }
        dictItemDao.insert(item);
        return item.getId();
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
