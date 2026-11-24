package avicit.form.datagovernance.mdm.service;

import avicit.form.datagovernance.mdm.dao.MdmRecordDao;
import avicit.form.datagovernance.mdm.dao.MdmTagDao;
import avicit.form.datagovernance.mdm.entity.MdmDomainTag;
import avicit.form.datagovernance.mdm.entity.MdmRecord;
import avicit.form.datagovernance.mdm.entity.MdmRecordTag;
import com.baomidou.dynamic.datasource.annotation.DS;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 主数据标签服务实现（2026-11-23）。
 *
 * <p>打标采用「全量覆盖」语义：把传入的 tagIds 视为该对象的最终标签集合，
 * 先清空再重建。这比逐个增删更符合前端「多选框一次提交」的交互，
 * 也避免了并发下的重复/遗留。</p>
 *
 * @author datagovernance Team
 */
@Service
@DS("lcqd")
public class MdmTagServiceImpl implements MdmTagService {

    private static final Logger log = LoggerFactory.getLogger(MdmTagServiceImpl.class);

    @Autowired
    private MdmTagDao mdmTagDao;

    @Autowired
    private MdmRecordDao mdmRecordDao;

    @Override
    public List<MdmDomainTag> getDomainTags(Long domainId) {
        List<MdmDomainTag> list = mdmTagDao.findDomainTags(domainId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    public List<MdmRecordTag> getRecordTags(Long recordId) {
        List<MdmRecordTag> list = mdmTagDao.findRecordTags(recordId);
        return list != null ? list : Collections.emptyList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int tagDomain(Long domainId, List<Long> tagIds, String taggedBy) {
        log.info("主数据域打标, domainId={}, tagCount={}", domainId, tagIds == null ? 0 : tagIds.size());
        mdmTagDao.deleteAllDomainTags(domainId);
        if (tagIds == null || tagIds.isEmpty()) {
            return 0;
        }
        int n = 0;
        for (Long tagId : tagIds) {
            if (tagId == null) continue;
            MdmDomainTag rel = new MdmDomainTag();
            rel.setDomainId(domainId);
            rel.setTagId(tagId);
            rel.setTaggedBy(taggedBy);
            mdmTagDao.insertDomainTag(rel);
            n++;
        }
        return n;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int tagRecord(Long recordId, List<Long> tagIds, String taggedBy) {
        // 记录标签冗余 DOMAIN_ID，便于驾驶舱按域聚合；记录不存在则拒绝打标
        MdmRecord record = mdmRecordDao.findRecordById(recordId);
        if (record == null) {
            throw new IllegalArgumentException("主数据记录不存在: " + recordId);
        }
        log.info("主数据记录打标, recordId={}, domainId={}, tagCount={}",
                recordId, record.getDomainId(), tagIds == null ? 0 : tagIds.size());
        mdmTagDao.deleteAllRecordTags(recordId);
        if (tagIds == null || tagIds.isEmpty()) {
            return 0;
        }
        int n = 0;
        for (Long tagId : tagIds) {
            if (tagId == null) continue;
            MdmRecordTag rel = new MdmRecordTag();
            rel.setRecordId(recordId);
            rel.setDomainId(record.getDomainId());
            rel.setTagId(tagId);
            rel.setTaggedBy(taggedBy);
            mdmTagDao.insertRecordTag(rel);
            n++;
        }
        return n;
    }

    @Override
    public int untagDomain(Long domainId, Long tagId) {
        return mdmTagDao.deleteDomainTag(domainId, tagId);
    }

    @Override
    public int untagRecord(Long recordId, Long tagId) {
        return mdmTagDao.deleteRecordTag(recordId, tagId);
    }

    @Override
    public List<Map<String, Object>> getAvailableTags() {
        List<Map<String, Object>> list = mdmTagDao.findAvailableTags();
        return list != null ? list : Collections.emptyList();
    }
}
