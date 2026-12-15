package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.SaleQuotaEditRecordMapper;
import com.huake.erp.business.entity.SaleQuotaEditRecord;
import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.enums.SaleQuotaEmpType;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.report.vo.req.quota.SaleQuotaReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SaleQuotaEditRecordService extends ServiceImpl<SaleQuotaEditRecordMapper, SaleQuotaEditRecord> {
    @Resource
    private SaleQuotaEmpService saleQuotaEmpService;
    @Resource
    private SysUserQueryService sysUserQueryService;

    public Page<SaleQuotaEditRecord> queryPage(SaleQuotaReqVo reqVo) {

        Page<SaleQuotaEditRecord> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.queryPage(reqVo, page);
    }

    public void insertYearRecord(List<SaleQuotaEmp> saleQuotaEmps, Integer year, Long deptId) {
        if (CollUtil.isEmpty(saleQuotaEmps)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SaleQuotaEmp> oldQuotas = saleQuotaEmpService.getSaleQuotaEmpByDeptId(user.getOrgId(), year,
                SaleQuotaEmpType.Yearly, deptId);
        if (CollUtil.isEmpty(oldQuotas)) {
            return;
        }
        buildData(saleQuotaEmps, oldQuotas);

    }

    public void insertMonthRecords(List<SaleQuotaEmp> saleQuotaEmps) {
        if (CollUtil.isEmpty(saleQuotaEmps)) {
            return;
        }
        SaleQuotaEmp emp = saleQuotaEmps.get(0);
        List<SaleQuotaEmp> oldQuotas = saleQuotaEmpService.list(new LambdaQueryWrapper<SaleQuotaEmp>()
                .eq(SaleQuotaEmp::getDeptId, emp.getDeptId())
                .eq(SaleQuotaEmp::getYear, emp.getYear())
                .eq(SaleQuotaEmp::getUserId, emp.getUserId()));
        if (CollUtil.isEmpty(oldQuotas)) {
            return;
        }
        buildData(saleQuotaEmps, oldQuotas);
    }

    private void buildData(List<SaleQuotaEmp> saleQuotaEmps, List<SaleQuotaEmp> oldQuotas) {
        Map<String, SaleQuotaEmp> oldQuotaMap = oldQuotas.stream().collect(
                Collectors.toMap(
                        SaleQuotaEmp::groupByDeptIdAndUserIdAndMonth,
                        Function.identity()
                )
        );
        List<SaleQuotaEditRecord> saves = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        Date operateTime = new Date();
        for (SaleQuotaEmp saleQuotaEmp : saleQuotaEmps) {
            SaleQuotaEmp oldQuota = oldQuotaMap.getOrDefault(saleQuotaEmp.groupByDeptIdAndUserIdAndMonth(),
                    new SaleQuotaEmp());
            SaleQuotaEditRecord saleQuotaEditRecord = new SaleQuotaEditRecord();
            saleQuotaEditRecord.setDataId(saleQuotaEmp.getId());
            saleQuotaEditRecord.setMonth(saleQuotaEmp.getMonth());
            saleQuotaEditRecord.setOrgId(user.getOrgId());
            saleQuotaEditRecord.setOperateBy(user.getUserId());
            saleQuotaEditRecord.setOperateTime(operateTime);
            if (!NumberUtil.equals(saleQuotaEmp.getPerformanceQuotaConfirm(), oldQuota.getPerformanceQuotaConfirm())) {
                saleQuotaEditRecord.setQuotaType(1);
                saleQuotaEditRecord.setBeforeEdit(Objects.isNull(oldQuota.getPerformanceQuotaConfirm())
                        ? "" : oldQuota.getPerformanceQuotaConfirm().stripTrailingZeros().toPlainString());
                saleQuotaEditRecord.setAfterEdit(Objects.isNull(saleQuotaEmp.getPerformanceQuotaConfirm())
                        ? "" : saleQuotaEmp.getPerformanceQuotaConfirm().stripTrailingZeros().toPlainString());
                saleQuotaEditRecord.setId(IdWorker.getId());
                saves.add(saleQuotaEditRecord);
            }
            if (!NumberUtil.equals(saleQuotaEmp.getChallengeQuotaConfirm(), oldQuota.getChallengeQuotaConfirm())) {
                SaleQuotaEditRecord copyProperties = BeanUtil.copyProperties(saleQuotaEditRecord, SaleQuotaEditRecord.class);
                copyProperties.setQuotaType(2);
                copyProperties.setBeforeEdit(Objects.isNull(oldQuota.getChallengeQuotaConfirm())
                        ? "" : oldQuota.getChallengeQuotaConfirm().stripTrailingZeros().toPlainString());
                copyProperties.setAfterEdit(Objects.isNull(saleQuotaEmp.getChallengeQuotaConfirm())
                        ? "" : saleQuotaEmp.getChallengeQuotaConfirm().stripTrailingZeros().toPlainString());
                copyProperties.setId(IdWorker.getId());
                saves.add(copyProperties);
            }
        }
        if (CollUtil.isNotEmpty(saves)) {
            this.saveBatch(saves);
        }
    }
}
