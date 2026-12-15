package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.huake.erp.business.dao.BaseCurrencySwitchBatchMapper;
import com.huake.erp.business.dao.SaleQuotaCompanyMapper;
import com.huake.erp.business.dao.SaleQuotaDeptMapper;
import com.huake.erp.business.dao.SaleQuotaEmpMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.enums.SaleQuotaEmpType;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeDTO;
import com.huake.erp.user.vo.req.SaleQuotaUserChangeItem;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 销售目标员工离职/调岗迁移服务
 *
 * @author lwk
 * @since 2026-08-18
 */
@Slf4j
@Service
public class SaleQuotaEmpMigrationService {

    @Resource
    private SaleQuotaEmpMapper saleQuotaEmpMapper;
    @Resource
    private SaleQuotaDeptMapper saleQuotaDeptMapper;
    @Resource
    private SaleQuotaCompanyMapper saleQuotaCompanyMapper;
    @Resource
    private BaseCurrencySwitchBatchMapper baseCurrencySwitchBatchMapper;
    @Resource
    private SysDeptService sysDeptService;
    private static final int ACTION_TYPE_DISABLE = 1;
    private static final int ACTION_TYPE_TRANSFER = 2;
    private static final int ACTION_TYPE_ENABLE = 3;
    private static final int STATUS_NORMAL = 0;
    private static final int STATUS_DISABLED = 1;
    private static final int STATUS_TRANSFERRED = 2;
    private static final int MAX_USER_BATCH_SIZE = 500;
    private static final int MAX_QUOTA_ROW_BATCH_SIZE = 500;

    /**
     * 一次查询核对事件涉及的全部组织，冻结异常交由原调用事务处理。
     */
    private void checkCurrencySwitch(SaleQuotaUserChangeDTO dto) {
        if (!JHLongUtil.isNotNullOrZero(dto.getTenantId())) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_QUOTA_PARAM_INVALID);
        }
        Set<Long> orgIds = dto.getItems().stream().filter(Objects::nonNull)
                .map(SaleQuotaUserChangeItem::getOrgId).filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        if (!orgIds.isEmpty() && baseCurrencySwitchBatchMapper.selectCount(
                Wrappers.<BizBaseCurrencySwitchBatch>lambdaQuery()
                        .eq(BizBaseCurrencySwitchBatch::getTenantId, dto.getTenantId())
                        .in(BizBaseCurrencySwitchBatch::getOrgId, orgIds)
                        .in(BizBaseCurrencySwitchBatch::getStatus, List.of(2, 4))) > 0) {
            log.warn("人员变更涉及冻结中的销售目标组织，tenantId = {}, orgCount = {}", dto.getTenantId(), orgIds.size());
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_FROZEN);
        }
    }

    /**
     * 处理人员变动对应的销售目标迁移，切换冻结期拒绝跨币修改目标。
     *
     * @param dto 用户变更及组织范围
     * @return 目标迁移结果
     */
    public MigrationResult handle(SaleQuotaUserChangeDTO dto) {
        MigrationResult total = new MigrationResult();
        if (dto == null || CollUtil.isEmpty(dto.getItems())) {
            return total;
        }
        if (dto.getActionType() == null || dto.getActionTime() == null
                || (dto.getActionType() != ACTION_TYPE_DISABLE
                && dto.getActionType() != ACTION_TYPE_TRANSFER
                && dto.getActionType() != ACTION_TYPE_ENABLE)) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_QUOTA_PARAM_INVALID);
        }

        log.info("销售目标人员迁移开始，tenantId = {}, actionType = {}, items = {}",
                dto.getTenantId(), dto.getActionType(), dto.getItems().size());
        // 1. 人事、用户接口不在 HTTP 冻结域，同步事件在任何目标读写前批量检查。
        checkCurrencySwitch(dto);
        Map<String, List<SaleQuotaUserChangeItem>> dateOrgGroup = dto.getItems().stream()
                .filter(i -> i != null && i.getOrgId() != null && i.getUserId() != null)
                .collect(Collectors.groupingBy(i -> {
                    LocalDateTime d = i.getDimissionDate() != null ? i.getDimissionDate() : dto.getActionTime();
                    return d.getYear() + "_" + d.getMonthValue() + "_" + d.getDayOfMonth() + "_" + i.getOrgId();
                }));

        // 2. 沿用原目标迁移及汇总流程，不在切换冻结期读写跨币目标。
        Map<Long, Set<Long>> leafDeptIdsByOrg = new HashMap<>();
        Map<Long, Set<Integer>> yearsByOrg = new HashMap<>();

        for (List<SaleQuotaUserChangeItem> groupItems : dateOrgGroup.values()) {
            if (CollUtil.isEmpty(groupItems)) {
                continue;
            }
            SaleQuotaUserChangeItem first = groupItems.get(0);
            LocalDateTime d = first.getDimissionDate() != null ? first.getDimissionDate() : dto.getActionTime();
            int actionYear = d.getYear();
            int actionMonth = d.getMonthValue();
            int actionDay = d.getDayOfMonth();
            Long orgId = first.getOrgId();

            OrgProcessResult result = processSingleOrg(
                    orgId, groupItems,
                    dto.getActionType(), actionYear, actionMonth, actionDay
            );
            leafDeptIdsByOrg.computeIfAbsent(orgId, key -> new HashSet<>()).addAll(result.touchedDeptIds);
            yearsByOrg.computeIfAbsent(orgId, key -> new HashSet<>()).addAll(result.touchedYears);
            total.successCount += result.successCount;
            total.skipCount += result.skipCount;
            total.releaseTask = AmountUtil.addSevenPlaces(total.releaseTask, result.releaseTask);
            total.releaseChallenge = AmountUtil.addSevenPlaces(total.releaseChallenge, result.releaseChallenge);
        }

        for (Map.Entry<Long, Set<Long>> entry : leafDeptIdsByOrg.entrySet()) {
            Set<Integer> yearSet = yearsByOrg.get(entry.getKey());
            if (CollUtil.isNotEmpty(entry.getValue()) && CollUtil.isNotEmpty(yearSet)) {
                refreshLeafDeptDerivedCurrentVersion(entry.getKey(), entry.getValue(), yearSet);
            }
        }
        log.info("销售目标人员迁移完成，tenantId = {}, successCount = {}, skipCount = {}",
                dto.getTenantId(), total.successCount, total.skipCount);
        return total;
    }

    private OrgProcessResult processSingleOrg(Long orgId,
                                              List<SaleQuotaUserChangeItem> orgItems,
                                              Integer actionType, int actionYear,
                                              int actionMonth, int actionDay) {
        OrgProcessResult result = new OrgProcessResult();
        Set<Long> userIds = orgItems.stream()
                .map(SaleQuotaUserChangeItem::getUserId)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(userIds)) {
            return result;
        }
        Map<Long, Set<Long>> userRemovedDeptMap = buildDeptMap(actionType, orgItems, true);
        Map<Long, Set<Long>> userAddedDeptMap = buildDeptMap(actionType, orgItems, false);
        Map<Long, Set<Long>> currentUserDeptMap = new HashMap<>();
        if (ACTION_TYPE_ENABLE == actionType) {
            currentUserDeptMap = sysDeptService.getUserDeptByUserIds(orgId, userIds).stream()
                    .collect(Collectors.toMap(SysUserDeptRespVo::getUserId,
                            this::getDeptIds,
                            (left, right) -> {
                                left.addAll(right);
                                return left;
                            }));
        }

        List<SaleQuotaEmp> allRows = saleQuotaEmpMapper.selectMigrationRows(orgId, userIds, actionYear);
        if (CollUtil.isEmpty(allRows)) {
            result.skipCount = userIds.size();
            return result;
        }
        Map<String, List<SaleQuotaEmp>> userYearGroup = allRows.stream()
                .collect(Collectors.groupingBy(r -> r.getUserId() + "_" + r.getYear()));
        List<SaleQuotaEmp> updateList = new ArrayList<>();
        Set<Long> changedUsers = new HashSet<>();
        BigDecimal totalReleaseTask = BigDecimal.ZERO;
        BigDecimal totalReleaseChallenge = BigDecimal.ZERO;

        for (Map.Entry<String, List<SaleQuotaEmp>> uyEntry : userYearGroup.entrySet()) {
            UserYearProcessResult uyResult = processUserYearGroup(
                    uyEntry, actionType, actionYear, actionMonth, actionDay,
                    userRemovedDeptMap, userAddedDeptMap, currentUserDeptMap
            );
            if (uyResult == null) {
                continue;
            }
            updateList.addAll(uyResult.updateList);
            if (CollUtil.isNotEmpty(uyResult.updateList)) {
                changedUsers.add(Long.valueOf(uyEntry.getKey().split("_")[0]));
            }
            totalReleaseTask = AmountUtil.addSevenPlaces(totalReleaseTask, uyResult.releaseTask);
            totalReleaseChallenge = AmountUtil.addSevenPlaces(totalReleaseChallenge, uyResult.releaseChallenge);
            result.touchedDeptIds.addAll(uyResult.touchedDeptIds);
            result.touchedYears.addAll(uyResult.touchedYears);
        }

        if (totalReleaseTask.compareTo(BigDecimal.ZERO) < 0
                || totalReleaseChallenge.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_QUOTA_RELEASE_NEGATIVE);
        }
        updateBatchByUser(updateList);
        result.successCount = changedUsers.size();
        result.skipCount = Math.max(0, userIds.size() - result.successCount);
        result.releaseTask = totalReleaseTask;
        result.releaseChallenge = totalReleaseChallenge;
        return result;
    }

    private Map<Long, Set<Long>> buildDeptMap(Integer actionType,
                                              List<SaleQuotaUserChangeItem> orgItems,
                                              boolean removed) {
        Map<Long, Set<Long>> deptMap = new HashMap<>();
        if (ACTION_TYPE_TRANSFER != actionType) {
            return deptMap;
        }
        for (SaleQuotaUserChangeItem item : orgItems) {
            List<Long> deptIds = removed ? item.getRemovedDeptIds() : item.getAddedDeptIds();
            if (CollUtil.isNotEmpty(deptIds)) {
                deptMap.computeIfAbsent(item.getUserId(), key -> new HashSet<>()).addAll(deptIds);
            }
        }
        return deptMap;
    }

    private Set<Long> getDeptIds(SysUserDeptRespVo userDept) {
        if (userDept == null || CollUtil.isEmpty(userDept.getDepts())) {
            return new HashSet<>();
        }
        return userDept.getDepts().stream()
                .map(dept -> dept.getDeptId())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private UserYearProcessResult processUserYearGroup(
            Map.Entry<String, List<SaleQuotaEmp>> uyEntry,
            Integer actionType, int actionYear, int actionMonth, int actionDay,
            Map<Long, Set<Long>> userRemovedDeptMap,
            Map<Long, Set<Long>> userAddedDeptMap,
            Map<Long, Set<Long>> currentUserDeptMap) {
        String[] uy = uyEntry.getKey().split("_");
        Long userId = Long.parseLong(uy[0]);
        Integer year = Integer.parseInt(uy[1]);
        List<SaleQuotaEmp> groupRows = uyEntry.getValue();

        int keepMonth = calcKeepMonth(year, actionYear, actionMonth, actionDay);

        if (ACTION_TYPE_ENABLE == actionType) {
            return buildEnableUpdates(groupRows, keepMonth, year, currentUserDeptMap.get(userId));
        }

        Set<Long> affectedDeptIds = ACTION_TYPE_DISABLE == actionType
                ? groupRows.stream().map(SaleQuotaEmp::getDeptId).filter(Objects::nonNull).collect(Collectors.toSet())
                : userRemovedDeptMap.get(userId);
        UserYearProcessResult result = buildSourceUpdates(groupRows, affectedDeptIds,
                keepMonth, actionType, year, actionYear);
        if (ACTION_TYPE_TRANSFER == actionType) {
            Set<Long> addedDeptIds = userAddedDeptMap.get(userId);
            if (CollUtil.isNotEmpty(addedDeptIds)) {
                result.updateList.addAll(buildTransferInUpdates(groupRows, addedDeptIds, keepMonth));
            }
        }
        return result;
    }

    private UserYearProcessResult buildSourceUpdates(List<SaleQuotaEmp> groupRows,
                                                     Set<Long> deptIds, int keepMonth,
                                                     Integer actionType, Integer year,
                                                     int actionYear) {
        if (CollUtil.isEmpty(deptIds)) {
            return new UserYearProcessResult();
        }
        List<SaleQuotaEmp> yearlyRows = groupRows.stream()
                .filter(r -> SaleQuotaEmpType.Yearly.getType().equals(r.getType())
                        && deptIds.contains(r.getDeptId()))
                .collect(Collectors.toList());
        List<SaleQuotaEmp> monthlyRows = groupRows.stream()
                .filter(r -> SaleQuotaEmpType.Monthly.getType().equals(r.getType())
                        && deptIds.contains(r.getDeptId()))
                .collect(Collectors.toList());
        Map<Long, List<SaleQuotaEmp>> monthlyByDept = monthlyRows.stream()
                .collect(Collectors.groupingBy(SaleQuotaEmp::getDeptId));
        return buildDeptUpdates(monthlyByDept, yearlyRows, keepMonth, actionType, year, actionYear);
    }

    private UserYearProcessResult buildEnableUpdates(List<SaleQuotaEmp> groupRows,
                                                     int keepMonth, Integer year, Set<Long> currentDeptIds) {
        UserYearProcessResult result = new UserYearProcessResult();
        Map<Long, SaleQuotaEmp> yearlyByDept = groupRows.stream()
                .filter(r -> SaleQuotaEmpType.Yearly.getType().equals(r.getType()))
                .collect(Collectors.toMap(SaleQuotaEmp::getDeptId, r -> r, (a, b) -> a));
        Set<Long> deptIds = groupRows.stream().map(SaleQuotaEmp::getDeptId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        for (Long deptId : deptIds) {
            SaleQuotaEmp yearlyRow = yearlyByDept.get(deptId);
            if (yearlyRow == null || !Objects.equals(yearlyRow.getStatus(), STATUS_DISABLED)) {
                continue;
            }
            int status = currentDeptIds != null && currentDeptIds.contains(deptId)
                    ? STATUS_NORMAL : STATUS_TRANSFERRED;
            List<SaleQuotaEmp> rows = groupRows.stream()
                    .filter(r -> deptId.equals(r.getDeptId()))
                    .collect(Collectors.toList());
            for (SaleQuotaEmp row : rows) {
                if (SaleQuotaEmpType.Yearly.getType().equals(row.getType())) {
                    result.updateList.add(buildStatusUpdate(row, status, keepMonth));
                } else if (row.getMonth() != null && row.getMonth() > keepMonth) {
                    result.updateList.add(buildStatusUpdate(row, status, keepMonth));
                }
            }
            result.touchedDeptIds.add(deptId);
            result.touchedYears.add(year);
        }
        return result;
    }

    private List<SaleQuotaEmp> buildTransferInUpdates(List<SaleQuotaEmp> groupRows,
                                                       Set<Long> addedDeptIds, int keepMonth) {
        List<SaleQuotaEmp> updates = new ArrayList<>();
        for (SaleQuotaEmp row : groupRows) {
            if (!addedDeptIds.contains(row.getDeptId()) || !Objects.equals(row.getStatus(), STATUS_TRANSFERRED)) {
                continue;
            }
            if (SaleQuotaEmpType.Yearly.getType().equals(row.getType())
                    || (row.getMonth() != null && row.getMonth() > keepMonth)) {
                updates.add(buildStatusUpdate(row, STATUS_NORMAL, keepMonth));
            }
        }
        return updates;
    }

    private SaleQuotaEmp buildStatusUpdate(SaleQuotaEmp row, int status, int disableMonth) {
        SaleQuotaEmp update = new SaleQuotaEmp();
        update.setId(row.getId());
        update.setUserId(row.getUserId());
        update.setStatus(status);
        update.setDisableMonth(disableMonth);
        return update;
    }

    int calcKeepMonth(Integer year, int actionYear, int actionMonth, int actionDay) {
        if (year < actionYear) {
            return 12;
        }
        if (year > actionYear) {
            return 0;
        }
        if (actionDay <= 14) {
            return actionMonth - 1;
        }
        return actionMonth;
    }

    private UserYearProcessResult buildDeptUpdates(Map<Long, List<SaleQuotaEmp>> monthlyByDept,
                                                   List<SaleQuotaEmp> yearlyRows,
                                                   int keepMonth, Integer actionType, Integer year,
                                                   int actionYear) {
        UserYearProcessResult result = new UserYearProcessResult();
        Set<Long> deptIds = new HashSet<>(monthlyByDept.keySet());
        yearlyRows.stream().map(SaleQuotaEmp::getDeptId).filter(Objects::nonNull).forEach(deptIds::add);
        for (Long deptId : deptIds) {
            DeptProcessResult dr = processDeptInUserYear(deptId,
                    monthlyByDept.getOrDefault(deptId, new ArrayList<>()), yearlyRows,
                    keepMonth, actionType, year, actionYear);
            if (dr == null) {
                continue;
            }
            result.updateList.addAll(dr.updateList);
            result.releaseTask = AmountUtil.addSevenPlaces(result.releaseTask, dr.releaseTask);
            result.releaseChallenge = AmountUtil.addSevenPlaces(result.releaseChallenge, dr.releaseChallenge);
            result.touchedDeptIds.add(deptId);
            result.touchedYears.add(year);
        }
        return result;
    }

    private DeptProcessResult processDeptInUserYear(Long deptId, List<SaleQuotaEmp> deptMonthly,
                                                    List<SaleQuotaEmp> yearlyRows, int keepMonth,
                                                    Integer actionType, Integer year, int actionYear) {
        SaleQuotaEmp yearlyRow = yearlyRows.stream()
                .filter(y -> deptId.equals(y.getDeptId()))
                .findFirst().orElse(null);
        if (ACTION_TYPE_TRANSFER == actionType && (yearlyRow == null
                || !Objects.equals(yearlyRow.getStatus(), STATUS_NORMAL))) {
            return null;
        }
        DeptProcessResult result = new DeptProcessResult();
        BigDecimal sumTaskDefault = BigDecimal.ZERO;
        BigDecimal sumChallengeDefault = BigDecimal.ZERO;
        BigDecimal sumTaskConfirm = BigDecimal.ZERO;
        BigDecimal sumChallengeConfirm = BigDecimal.ZERO;
        boolean allTaskConfirmed = true;
        boolean allChallengeConfirmed = true;

        for (SaleQuotaEmp monthlyRow : deptMonthly) {
            MonthProcessResult mr = processMonthlyRow(monthlyRow, keepMonth, actionType);
            if (mr != null) {
                if (mr.updateRow != null) {
                    result.updateList.add(mr.updateRow);
                }
            }
            Integer m = monthlyRow.getMonth();
            if (m != null && m <= keepMonth) {
                sumTaskDefault = AmountUtil.addSevenPlaces(sumTaskDefault,
                        defaultIfNull(monthlyRow.getPerformanceQuota(), BigDecimal.ZERO));
                sumChallengeDefault = AmountUtil.addSevenPlaces(sumChallengeDefault,
                        defaultIfNull(monthlyRow.getChallengeQuota(), BigDecimal.ZERO));
                if (monthlyRow.getPerformanceQuotaConfirm() == null) {
                    allTaskConfirmed = false;
                } else {
                    sumTaskConfirm = AmountUtil.addSevenPlaces(sumTaskConfirm, monthlyRow.getPerformanceQuotaConfirm());
                }
                if (monthlyRow.getChallengeQuotaConfirm() == null) {
                    allChallengeConfirmed = false;
                } else {
                    sumChallengeConfirm = AmountUtil.addSevenPlaces(sumChallengeConfirm, monthlyRow.getChallengeQuotaConfirm());
                }
            }
        }

        if (yearlyRow != null) {
            SaleQuotaEmp yearUpdate = buildYearlyUpdate(yearlyRow, sumTaskDefault,
                    allTaskConfirmed ? sumTaskConfirm : null,
                    sumChallengeDefault, allChallengeConfirmed ? sumChallengeConfirm : null,
                    keepMonth, actionType);
            if (yearUpdate != null) {
                result.updateList.add(yearUpdate);
                BigDecimal oldTask = defaultIfNull(yearlyRow.getPerformanceQuotaCal(), BigDecimal.ZERO);
                BigDecimal oldChallenge = defaultIfNull(yearlyRow.getChallengeQuotaCal(), BigDecimal.ZERO);
                BigDecimal newTask = effectiveQuotaAfterUpdate(yearlyRow.getPerformanceQuota(),
                        yearlyRow.getPerformanceQuotaConfirm(),
                        yearUpdate.getPerformanceQuota(), yearUpdate.getPerformanceQuotaConfirm());
                BigDecimal newChallenge = effectiveQuotaAfterUpdate(yearlyRow.getChallengeQuota(),
                        yearlyRow.getChallengeQuotaConfirm(),
                        yearUpdate.getChallengeQuota(), yearUpdate.getChallengeQuotaConfirm());
                BigDecimal diffTask = AmountUtil.subtractSevenPlaces(oldTask, newTask);
                BigDecimal diffChallenge = AmountUtil.subtractSevenPlaces(oldChallenge, newChallenge);
                result.releaseTask = AmountUtil.addSevenPlaces(result.releaseTask, diffTask);
                result.releaseChallenge = AmountUtil.addSevenPlaces(result.releaseChallenge, diffChallenge);
            }
        }
        return result;
    }

    private MonthProcessResult processMonthlyRow(SaleQuotaEmp monthlyRow, int keepMonth, Integer actionType) {
        Integer m = monthlyRow.getMonth();
        if (m == null) {
            return null;
        }
        MonthProcessResult result = new MonthProcessResult();
        if (m <= keepMonth) {
            return result;
        }
        SaleQuotaEmp updateRow = new SaleQuotaEmp();
        updateRow.setId(monthlyRow.getId());
        updateRow.setUserId(monthlyRow.getUserId());
        updateRow.setStatus(nextSourceStatus(monthlyRow.getStatus(), actionType));
        updateRow.setDisableMonth(keepMonth);
        updateRow.setPerformanceQuota(BigDecimal.ZERO);
        updateRow.setPerformanceQuotaConfirm(BigDecimal.ZERO);
        updateRow.setChallengeQuota(BigDecimal.ZERO);
        updateRow.setChallengeQuotaConfirm(BigDecimal.ZERO);
        result.updateRow = updateRow;
        return result;
    }

    private SaleQuotaEmp buildYearlyUpdate(SaleQuotaEmp yearlyRow, BigDecimal sumTaskDefault,
                                           BigDecimal sumTaskConfirm,
                                           BigDecimal sumChallengeDefault,
                                           BigDecimal sumChallengeConfirm, int keepMonth,
                                           Integer actionType) {
        SaleQuotaEmp yearUpdate = new SaleQuotaEmp();
        yearUpdate.setId(yearlyRow.getId());
        yearUpdate.setUserId(yearlyRow.getUserId());
        yearUpdate.setStatus(nextSourceStatus(yearlyRow.getStatus(), actionType));
        yearUpdate.setDisableMonth(keepMonth);
        yearUpdate.setUnassignedQuota(BigDecimal.ZERO);
        boolean yearlyChanged = false;
        if (!Objects.equals(yearlyRow.getPerformanceQuota(), sumTaskDefault)
                || (sumTaskConfirm != null
                && !Objects.equals(yearlyRow.getPerformanceQuotaConfirm(), sumTaskConfirm))
                || !Objects.equals(yearlyRow.getChallengeQuota(), sumChallengeDefault)
                || (sumChallengeConfirm != null
                && !Objects.equals(yearlyRow.getChallengeQuotaConfirm(), sumChallengeConfirm))) {
            yearUpdate.setPerformanceQuota(sumTaskDefault);
            yearUpdate.setPerformanceQuotaConfirm(sumTaskConfirm);
            yearUpdate.setChallengeQuota(sumChallengeDefault);
            yearUpdate.setChallengeQuotaConfirm(sumChallengeConfirm);
            yearlyChanged = true;
        }
        boolean statusChanged = !Objects.equals(yearlyRow.getStatus(), yearUpdate.getStatus())
                || !Objects.equals(yearlyRow.getDisableMonth(), keepMonth);
        boolean unassignedChanged = yearlyRow.getUnassignedQuota() != null
                && BigDecimal.ZERO.compareTo(yearlyRow.getUnassignedQuota()) != 0;
        if (statusChanged || unassignedChanged) {
            yearlyChanged = true;
        }
        if (!yearlyChanged) {
            return null;
        }
        return yearUpdate;
    }

    private BigDecimal effectiveQuotaAfterUpdate(BigDecimal currentDefault, BigDecimal currentConfirm,
                                                 BigDecimal defaultQuota, BigDecimal confirmQuota) {
        BigDecimal actualDefault = defaultQuota == null ? currentDefault : defaultQuota;
        BigDecimal actualConfirm = confirmQuota == null
                ? currentConfirm : confirmQuota;
        return defaultIfNull(actualConfirm, defaultIfNull(actualDefault, BigDecimal.ZERO));
    }

    private int nextSourceStatus(Integer currentStatus, Integer actionType) {
        if (Objects.equals(currentStatus, STATUS_DISABLED)) {
            return STATUS_DISABLED;
        }
        if (ACTION_TYPE_DISABLE == actionType) {
            return STATUS_DISABLED;
        }
        return STATUS_TRANSFERRED;
    }

    private void refreshLeafDeptDerivedCurrentVersion(Long orgId,
                                                      Set<Long> leafDeptIds, Set<Integer> yearSet) {
        // 禁止调用 empToDeptSave/newVersion/saveCompanyVersion/insert/insertOrUpdate 等新建版本方法，仅 update 现有版本行
        if (CollUtil.isEmpty(leafDeptIds) || CollUtil.isEmpty(yearSet) || orgId == null) {
            return;
        }
        List<Long> deptIdList = new ArrayList<>(leafDeptIds);
        for (Integer year : yearSet) {
            processDeptYearRefresh(orgId, deptIdList, year);
        }
    }

    private void processDeptYearRefresh(Long orgId, List<Long> deptIdList, Integer year) {
        Long latestCompanyQuotaId = resolveLatestCompanyQuotaId(orgId, year);
        if (latestCompanyQuotaId == null) {
            return;
        }
        List<SaleQuotaDept> deptRows = saleQuotaDeptMapper.selectMigrationDeptRows(
                orgId, year, latestCompanyQuotaId, deptIdList);
        if (CollUtil.isEmpty(deptRows)) {
            return;
        }
        Map<Long, SaleQuotaDept> deptRowMap = pickPrimaryRowPerDept(deptRows);
        List<SaleQuotaDept> updateRows = new ArrayList<>();
        for (Long deptId : deptIdList) {
            SaleQuotaDept updateRow = buildDeptDerivedUpdate(orgId, deptId, year, deptRowMap);
            if (updateRow != null) {
                updateRows.add(updateRow);
            }
        }
        if (CollUtil.isNotEmpty(updateRows)) {
            saleQuotaDeptMapper.batchUpdateMigrationDerived(updateRows);
        }
    }

    private SaleQuotaDept buildDeptDerivedUpdate(Long orgId, Long deptId, Integer year,
                                                 Map<Long, SaleQuotaDept> deptRowMap) {
        SaleQuotaDept deptRow = deptRowMap.get(deptId);
        if (deptRow == null) {
            return null;
        }
        BigDecimal[] sumPair = sumEmpYearlyQuotaByDeptYear(orgId, deptId, year);
        BigDecimal allocatedTask = sumPair[0];
        BigDecimal allocatedChallenge = sumPair[1];
        BigDecimal taskQuota = defaultIfNull(deptRow.getPerformanceQuotaCal(), BigDecimal.ZERO);
        BigDecimal challengeQuota = defaultIfNull(deptRow.getChallengeQuotaCal(), BigDecimal.ZERO);
        BigDecimal unassignedTask = AmountUtil.subtractSevenPlaces(taskQuota, allocatedTask);
        BigDecimal unassignedChallenge = AmountUtil.subtractSevenPlaces(challengeQuota, allocatedChallenge);

        boolean needUpdate = !Objects.equals(deptRow.getAllocatedQuota(), allocatedTask)
                || !Objects.equals(deptRow.getUnassignedTaskQuota(), unassignedTask)
                || !Objects.equals(deptRow.getUnassignedChallengeQuota(), unassignedChallenge);
        if (!needUpdate) {
            return null;
        }
        SaleQuotaDept updateRow = new SaleQuotaDept();
        updateRow.setId(deptRow.getId());
        updateRow.setAllocatedQuota(allocatedTask);
        updateRow.setUnassignedTaskQuota(unassignedTask);
        updateRow.setUnassignedChallengeQuota(unassignedChallenge);
        return updateRow;
    }

    private Long resolveLatestCompanyQuotaId(Long orgId, Integer year) {
        SaleQuotaCompany company = saleQuotaCompanyMapper.selectMigrationLatest(orgId, year);
        return company == null ? null : company.getId();
    }

    private Map<Long, SaleQuotaDept> pickPrimaryRowPerDept(List<SaleQuotaDept> rows) {
        Map<Long, List<SaleQuotaDept>> byDept = rows.stream()
                .collect(Collectors.groupingBy(SaleQuotaDept::getDeptId));
        Map<Long, SaleQuotaDept> result = new HashMap<>();
        for (Map.Entry<Long, List<SaleQuotaDept>> entry : byDept.entrySet()) {
            result.put(entry.getKey(), pickBestRow(entry.getValue()));
        }
        return result;
    }

    private SaleQuotaDept pickBestRow(List<SaleQuotaDept> list) {
        for (SaleQuotaDept r : list) {
            if (Boolean.TRUE.equals(r.getIsLeaf())
                    && !Objects.equals(r.getDeptId(), r.getParentId())) {
                return r;
            }
        }
        for (SaleQuotaDept r : list) {
            if (Boolean.TRUE.equals(r.getIsLeaf())) {
                return r;
            }
        }
        return list.get(0);
    }

    private BigDecimal[] sumEmpYearlyQuotaByDeptYear(Long orgId, Long deptId, Integer year) {
        List<SaleQuotaEmp> yearlyEmps = saleQuotaEmpMapper.selectMigrationYearlyRows(orgId, deptId, year);
        BigDecimal sumTask = BigDecimal.ZERO;
        BigDecimal sumChallenge = BigDecimal.ZERO;
        for (SaleQuotaEmp e : yearlyEmps) {
            BigDecimal t = defaultIfNull(e.getPerformanceQuotaCal(), BigDecimal.ZERO);
            BigDecimal c = defaultIfNull(e.getChallengeQuotaCal(), BigDecimal.ZERO);
            sumTask = AmountUtil.addSevenPlaces(sumTask, t);
            sumChallenge = AmountUtil.addSevenPlaces(sumChallenge, c);
        }
        return new BigDecimal[]{sumTask, sumChallenge};
    }

    private BigDecimal defaultIfNull(BigDecimal v, BigDecimal def) {
        return v == null ? def : v;
    }

    /**
     * 按员工分组，每批最多锁定并更新 500 名员工的目标记录。
     */
    private void updateBatchByUser(List<SaleQuotaEmp> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        Map<Long, List<SaleQuotaEmp>> userUpdateMap = list.stream()
                .filter(item -> item.getId() != null && item.getUserId() != null)
                .collect(Collectors.groupingBy(SaleQuotaEmp::getUserId));
        List<Long> userIds = new ArrayList<>(userUpdateMap.keySet());
        userIds.sort(Comparator.naturalOrder());
        for (List<Long> userBatch : CollUtil.split(userIds, MAX_USER_BATCH_SIZE)) {
            List<SaleQuotaEmp> updateRows = userBatch.stream()
                    .flatMap(userId -> userUpdateMap.get(userId).stream())
                    .collect(Collectors.toList());
            List<Long> idsToLock = updateRows.stream()
                    .map(SaleQuotaEmp::getId)
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
            saleQuotaEmpMapper.lockByIds(idsToLock);
            for (List<SaleQuotaEmp> quotaRowBatch : CollUtil.split(updateRows, MAX_QUOTA_ROW_BATCH_SIZE)) {
                saleQuotaEmpMapper.batchUpdateMigration(quotaRowBatch);
            }
        }
    }

    private static class OrgProcessResult {
        Set<Long> touchedDeptIds = new HashSet<>();
        Set<Integer> touchedYears = new HashSet<>();
        int successCount;
        int skipCount;
        BigDecimal releaseTask = BigDecimal.ZERO;
        BigDecimal releaseChallenge = BigDecimal.ZERO;
    }

    private static class UserYearProcessResult {
        List<SaleQuotaEmp> updateList = new ArrayList<>();
        BigDecimal releaseTask = BigDecimal.ZERO;
        BigDecimal releaseChallenge = BigDecimal.ZERO;
        Set<Long> touchedDeptIds = new HashSet<>();
        Set<Integer> touchedYears = new HashSet<>();
    }

    private static class DeptProcessResult {
        List<SaleQuotaEmp> updateList = new ArrayList<>();
        BigDecimal releaseTask = BigDecimal.ZERO;
        BigDecimal releaseChallenge = BigDecimal.ZERO;
    }

    private static class MonthProcessResult {
        SaleQuotaEmp updateRow;
    }

    public static class MigrationResult {
        private int successCount;
        private int skipCount;
        private BigDecimal releaseTask = BigDecimal.ZERO;
        private BigDecimal releaseChallenge = BigDecimal.ZERO;

        public int getSuccessCount() {
            return successCount;
        }

        public int getSkipCount() {
            return skipCount;
        }

        public BigDecimal getReleaseTask() {
            return releaseTask;
        }

        public BigDecimal getReleaseChallenge() {
            return releaseChallenge;
        }
    }
}
