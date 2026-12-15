package com.huake.erp.co.service.report;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrRecordActivityMapper;
import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrRecordVersionMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRecordActivity;
import com.huake.erp.co.entity.report.CoWrRecordVersion;
import com.huake.erp.co.enums.report.ActivityTypeEnum;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.enums.report.RecordStatusEnum;
import com.huake.erp.co.enums.report.VersionStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 工作报告中心-自动归档服务
 * <p>
 * 扫描到达自动归档时点的报告（审阅完成时点 + auto_archive_days）并逐条归档；
 * 单条失败不影响其它记录。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrArchiveService extends ServiceImpl<CoWrRecordMapper, CoWrRecord> {

    @Resource
    private CoWrRecordVersionMapper coWrRecordVersionMapper;

    @Resource
    private CoWrRecordActivityMapper coWrRecordActivityMapper;

    @Resource
    private CoWrLogService coWrLogService;

    /**
     * 查询自动归档候选集
     *
     * @param now 当前时间
     * @return 候选报告
     */
    public List<CoWrRecord> autoArchiveCandidates(Date now) {
        if (now == null) {
            return Collections.emptyList();
        }
        return baseMapper.selectAutoArchiveCandidates(now);
    }

    /**
     * 归档单条报告
     *
     * @param recordId     报告ID
     * @param operatorName 操作人姓名（系统）
     * @return 是否归档成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean archiveOne(Long recordId, String operatorName) {
        CoWrRecord record = baseMapper.selectById(recordId);
        if (record == null || !Objects.equals(record.getStatus(), RecordStatusEnum.REVIEWED.getCode())) {
            return false;
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(recordId);
        record.setArchivedFromStatus(record.getStatus());
        record.setStatus(RecordStatusEnum.ARCHIVED.getCode());
        record.setArchiveName(operatorName);
        record.setArchiveTime(new Date());
        updateById(record);
        if (latest != null) {
            latest.setVersionStatus(VersionStatusEnum.ARCHIVED.getCode());
            coWrRecordVersionMapper.updateById(latest);
        }
        CoWrRecordActivity activity = new CoWrRecordActivity();
        activity.setRecordId(recordId);
        activity.setVersionId(latest == null ? null : latest.getVersionId());
        activity.setOrgId(record.getOrgId());
        activity.setActivityType(ActivityTypeEnum.ARCHIVE.getCode());
        activity.setOperatorName(operatorName);
        coWrRecordActivityMapper.insert(activity);
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), recordId, record.getTitle(), "归档", operatorName);
        return true;
    }
}
