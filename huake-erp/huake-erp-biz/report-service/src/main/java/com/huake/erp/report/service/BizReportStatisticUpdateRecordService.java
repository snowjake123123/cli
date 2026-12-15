package com.huake.erp.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.resp.BizReportStatisticUpdateRecord;
import com.huake.erp.report.dao.BizReportStatisticUpdateRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 出口订单分析表服务类
 *
 * @author heyangyang
 * @since 2024-10-31
 */
@Service
@Slf4j
public class BizReportStatisticUpdateRecordService extends ServiceImpl<BizReportStatisticUpdateRecordMapper, BizReportStatisticUpdateRecord> {


    public BizReportStatisticUpdateRecord getByOrgId(Long orgId, Integer reportType) {
        LambdaQueryWrapper<BizReportStatisticUpdateRecord> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BizReportStatisticUpdateRecord::getOrgId, orgId);
        queryWrapper.eq(BizReportStatisticUpdateRecord::getReportType, reportType);
        List<BizReportStatisticUpdateRecord> updateRecords = baseMapper.selectList(queryWrapper);
        if (updateRecords.isEmpty()) {
            return null;
        }
        updateRecords = updateRecords.stream().sorted(Comparator.comparing(BizReportStatisticUpdateRecord::getLatestUpdateTime).reversed()).collect(Collectors.toList());
        return updateRecords.get(0);
    }

    public void updateLatestUpdateRecord(Long orgId, Integer reportType) {
        BizReportStatisticUpdateRecord updateRecord = getByOrgId(orgId, reportType);
        if (updateRecord == null) {
            updateRecord = new BizReportStatisticUpdateRecord();
            updateRecord.setOrgId(orgId);
            updateRecord.setReportType(reportType);
        }
        updateRecord.setLatestUpdateTime(new Date());
        saveOrUpdate(updateRecord);
    }
}
