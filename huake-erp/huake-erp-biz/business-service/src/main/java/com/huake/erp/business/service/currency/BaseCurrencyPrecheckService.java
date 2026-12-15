package com.huake.erp.business.service.currency;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.BaseCurrencyRecalcMapper;
import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.business.entity.BizBaseCurrencySwitchError;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.OrgBaseCurrencyLockService;
import com.huake.erp.business.vo.resp.OrgBaseCurrencySwitchPrecheckRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * 本位币切换预检服务（GGXM-2285，TDD 7.2）。
 *
 * <p>逐表统计受影响行数与业务日期分布（E-01 兜底计数），并按实际业务日期集合验证
 * 两跳汇率（旧本位→CNY、新本位→CNY）在 7 日回退窗口内的可用性；缺失日期写入异常
 * 清单（error_type=2）并判预检不通过；保存前尚无批次 ID 时只返回诊断，不写异常清单。Saga 在途单提示项一并写入摘要。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Service
public class BaseCurrencyPrecheckService {

    /**
     * 异常类型：目标币别无汇率数据。
     */
    private static final int ERROR_TYPE_RATE_MISSING = 2;

    /**
     * 日期分批查询牌价的批大小。
     */
    private static final int DATE_QUERY_BATCH = 500;

    @Resource
    private BaseCurrencyRecalcMapper recalcMapper;
    @Resource
    private OrgBaseCurrencyLockService lockService;
    @Resource
    private BaseCurrencySwitchErrorService errorService;
    @Resource
    private SysExchangeRateService sysExchangeRateService;
    @Resource
    private BaseCurrencySaleThresholdService saleThresholdService;
    @Resource
    private BaseCurrencySwitchAmountLogService amountLogService;

    /**
     * 只读检查业务单据限制，保存和到期执行仍会重新核对。
     *
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @return 开关、业务存在性和是否允许继续
     */
    public OrgBaseCurrencySwitchPrecheckRespVo precheckDocuments(Long orgId, Long tenantId) {
        OrgBaseCurrencySwitchPrecheckRespVo result = new OrgBaseCurrencySwitchPrecheckRespVo();
        result.setAllowExistingDocuments(lockService.isAllowExistingDocuments());
        result.setHasBusinessDocuments(lockService.existsAnyLockScopeData(orgId, tenantId));
        result.setPassed(result.isAllowExistingDocuments() || !result.isHasBusinessDocuments());
        if (!result.isPassed()) {
            result.setErrorCode(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_DOCUMENTS_EXIST.getCode());
        }
        log.info("本位币单据限制预检，orgId = {}, passed = {}, hasDocuments = {}",
                orgId, result.isPassed(), result.isHasBusinessDocuments());
        return result;
    }

    /**
     * 完整预检：逐表统计、汇率覆盖验证；已持久化的执行批次同时记录异常清单。
     *
     * @param batch 切换上下文；保存前无 ID，startTime 为本次检查时间，执行时为实际开始时间
     * @return 预检摘要（passed/tableStats/fallbackDateCount/rateMissing/ownershipErrors/dateErrors/sagaHint）
     */
    public Map<String, Object> precheck(BizBaseCurrencySwitchBatch batch) {
        log.info("本位币切换预检开始，batchId = {}, orgId = {}, {} -> {}",
                batch.getId(), batch.getOrgId(), batch.getFromCurrencyName(), batch.getToCurrencyName());
        if (batch.getStartTime() == null) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_STATUS_INVALID);
        }
        OrgBaseCurrencySwitchPrecheckRespVo documents = precheckDocuments(batch.getOrgId(), batch.getTenantId());
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("allowExistingDocuments", documents.isAllowExistingDocuments());
        summary.put("hasBusinessDocuments", documents.isHasBusinessDocuments());
        summary.put("documentsAllowed", documents.isPassed());
        summary.put("documentErrorCode", documents.getErrorCode());
        if (!documents.isPassed()) {
            summary.put("passed", false);
            return summary;
        }
        amountLogService.validateRecoverySchema(batch);
        boolean thresholdHasAmount = saleThresholdService.validate(batch);
        Long tenantId = batch.getTenantId();
        List<Map<String, Object>> tableStats = new ArrayList<>();
        List<Map<String, Object>> dateErrors = new ArrayList<>();
        Set<String> allBizDates = new TreeSet<>();
        if (thresholdHasAmount) {
            allBizDates.add(DateUtil.formatDate(batch.getStartTime()));
        }
        long totalRows = 0L;
        long fallbackTotal = 0L;
        // 无组织字段的历史行先核对真实归属，异常按表记录数量和样例，不静默遗漏金额。
        List<Map<String, Object>> ownershipErrors = recalcMapper.selectUnresolvedOwners(
                BaseCurrencyRecalcTables.ownerScopedTables(), tenantId);
        if (CollUtil.isNotEmpty(ownershipErrors)) {
            log.warn("本位币预检发现无法归属的金额行，batchId = {}, details = {}", batch.getId(), ownershipErrors);
        }
        // 1. 逐表统计行数/兜底数/日期分布
        for (BaseCurrencyRecalcTable cfg : BaseCurrencyRecalcTables.all()) {
            List<Map<String, Object>> statRows = recalcMapper.countRecalcRows(cfg, batch);
            Map<String, Object> stat = statRows.isEmpty() ? Map.of() : statRows.get(0);
            long rowCount = toLong(stat.get("row_count"));
            long fallback = toLong(stat.get("fallback_count"));
            totalRows += rowCount;
            fallbackTotal += fallback;
            if (rowCount > 0) {
                List<Date> dates = recalcMapper.selectDistinctBizDates(cfg, batch);
                for (Date date : dates) {
                    if (date != null) {
                        allBizDates.add(DateUtil.formatDate(date));
                    } else {
                        dateErrors.add(Map.of("tableName", cfg.getTableName(),
                                "columns", String.join(",", cfg.getAmountColumns())));
                    }
                }
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("tableName", cfg.getTableName());
            // 同表拆段（如 fms_apply_bill_relation_order）时按列名区分统计行
            row.put("columns", String.join(",", cfg.getAmountColumns()));
            row.put("rowCount", rowCount);
            row.put("fallbackDateCount", fallback);
            row.put("minDate", stat.get("min_date"));
            row.put("maxDate", stat.get("max_date"));
            tableStats.add(row);
        }
        if (!dateErrors.isEmpty()) {
            log.warn("本位币预检发现待换算记录无业务日期，batchId = {}, details = {}", batch.getId(), dateErrors);
        }
        // 2. 汇率覆盖验证（与执行器 getCrossRate 的 7 日回退口径一致）
        List<String> missingDates = verifyRateCoverage(batch, allBizDates);
        // 3. 保存前无持久化批次，只返回诊断，避免生成无主异常记录。
        if (CollUtil.isNotEmpty(missingDates) && JHLongUtil.isNotNullOrZero(batch.getId())) {
            saveRateMissingErrors(batch, missingDates);
        }
        // 4. 汇总
        boolean passed = missingDates.isEmpty() && ownershipErrors.isEmpty() && dateErrors.isEmpty();
        summary.put("passed", passed);
        summary.put("salesRestatementDate", DateUtil.formatDate(batch.getStartTime()));
        summary.put("saleThresholdHasAmount", thresholdHasAmount);
        summary.put("ownershipErrors", ownershipErrors);
        summary.put("dateErrors", dateErrors);
        summary.put("totalRows", totalRows);
        summary.put("fallbackDateCount", fallbackTotal);
        summary.put("bizDateCount", allBizDates.size());
        summary.put("rateMissingDates", missingDates.size());
        summary.put("tableStats", tableStats);
        // TX-164 配套提示：切换执行会冻结业务写入，且依赖 Saga 重试的红冲/结转单需等待完成
        summary.put("sagaHint", "切换执行期间该组织业务写入将临时冻结；如有执行中/待重试的库存成本 Saga 单据，" + "其重试将在解冻后按新本位继续，幂等安全");
        log.info("本位币切换预检完成，batchId = {}, passed = {}, totalRows = {}, missingDates = {}",
                batch.getId(), passed, totalRows, missingDates.size());
        return summary;
    }

    /**
     * 保存前和执行前使用同一预检结论及错误优先级，失败时返回国际化业务错误。
     *
     * @param summary 完整预检摘要
     * @throws ServiceException 业务单据限制、归属、日期或汇率校验不通过
     */
    public void assertPassed(Map<String, Object> summary) {
        if (Boolean.TRUE.equals(summary.get("passed"))) {
            return;
        }
        if (Boolean.FALSE.equals(summary.get("documentsAllowed"))) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_DOCUMENTS_EXIST);
        }
        if (summary.get("ownershipErrors") instanceof List<?> errors && !errors.isEmpty()) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_ORG_UNRESOLVED);
        }
        if (summary.get("dateErrors") instanceof List<?> errors && !errors.isEmpty()) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_BIZ_DATE_MISSING);
        }
        throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_RATE_NOT_FOUND);
    }

    /**
     * 验证全部业务日期的两跳汇率可用性（每日期在自身及向前 6 日窗口内有牌价即通过，
     * 与 SysExchangeRateService#getCrossRate 的 C-01 回退口径一致）。
     *
     * @param batch      切换批次
     * @param allBizDates 去重业务日期串集合（yyyy-MM-dd，升序）
     * @return 无法取得汇率的日期列表
     */
    private List<String> verifyRateCoverage(BizBaseCurrencySwitchBatch batch, Set<String> allBizDates) {
        String fromCurrency = batch.getFromCurrencyName();
        String toCurrency = batch.getToCurrencyName();
        boolean fromIsCny = "CNY".equalsIgnoreCase(fromCurrency);
        boolean toIsCny = "CNY".equalsIgnoreCase(toCurrency);
        // 收集需要牌价的币别与覆盖窗口日期全集（业务日期及其前 6 日）
        Set<String> windowDates = new HashSet<>();
        for (String dateStr : allBizDates) {
            Date date = DateUtil.parseDate(dateStr);
            for (int i = 0; i < 7; i++) {
                windowDates.add(DateUtil.formatDate(DateUtil.offsetDay(date, -i)));
            }
        }
        Set<String> fromRateDates = fromIsCny ? null : loadRateDates(fromCurrency, windowDates);
        Set<String> toRateDates = toIsCny ? null : loadRateDates(toCurrency, windowDates);
        List<String> missing = new ArrayList<>();
        for (String dateStr : allBizDates) {
            Date date = DateUtil.parseDate(dateStr);
            if (!fromIsCny && !hasRateInFallbackWindow(fromRateDates, date)) {
                missing.add(dateStr + ":" + fromCurrency);
            }
            if (!toIsCny && !hasRateInFallbackWindow(toRateDates, date)) {
                missing.add(dateStr + ":" + toCurrency);
            }
        }
        return missing;
    }

    /**
     * 分批查询某币别在日期集合内有收盘牌价的日期。
     *
     * @param currencyName 币别英文简称
     * @param windowDates  日期全集
     * @return 有牌价的日期串集合
     */
    private Set<String> loadRateDates(String currencyName, Set<String> windowDates) {
        Set<String> rateDates = new HashSet<>();
        List<String> dateList = new ArrayList<>(windowDates);
        for (int i = 0; i < dateList.size(); i += DATE_QUERY_BATCH) {
            List<String> sub = dateList.subList(i, Math.min(i + DATE_QUERY_BATCH, dateList.size()));
            Map<String, BigDecimal> rateMap = sysExchangeRateService.listBySubmitDateAndCurrency(
                    new HashSet<>(sub), Set.of(currencyName));
            for (String dateStr : sub) {
                BigDecimal rate = rateMap.get(currencyName + "-" + dateStr);
                if (rate != null && rate.signum() > 0) {
                    rateDates.add(dateStr);
                }
            }
        }
        return rateDates;
    }

    /**
     * 判断业务日期在 7 日回退窗口内是否有牌价。
     *
     * @param rateDates 有牌价日期集合
     * @param bizDate   业务日期
     * @return true=可用
     */
    private boolean hasRateInFallbackWindow(Set<String> rateDates, Date bizDate) {
        for (int i = 0; i < 7; i++) {
            if (rateDates.contains(DateUtil.formatDate(DateUtil.offsetDay(bizDate, -i)))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 缺失汇率日期写入异常清单（日期级条目，rowId 为空）。
     *
     * @param batch        切换批次
     * @param missingDates 缺失明细（日期:币别）
     */
    private void saveRateMissingErrors(BizBaseCurrencySwitchBatch batch, List<String> missingDates) {
        List<BizBaseCurrencySwitchError> errors = new ArrayList<>(missingDates.size());
        for (String missing : missingDates) {
            String[] parts = missing.split(":");
            BizBaseCurrencySwitchError error = new BizBaseCurrencySwitchError();
            error.setId(IdWorker.getId());
            error.setBatchId(batch.getId());
            error.setTenantId(batch.getTenantId());
            error.setOrgId(batch.getOrgId());
            error.setCurrencyName(parts.length > 1 ? parts[1] : null);
            error.setBizDate(DateUtil.parseDate(parts[0]));
            error.setErrorType(ERROR_TYPE_RATE_MISSING);
            error.setErrorDesc("业务日期 " + parts[0] + " 币别 " + (parts.length > 1 ? parts[1] : "")
                    + " 近 7 个自然日内无可用牌价，无法换算");
            error.setCreateTime(new Date());
            errors.add(error);
        }
        // 异常清单为提示性数据，入库失败不阻断预检结论
        try {
            errorService.saveBatch(errors);
        } catch (RuntimeException e) {
            log.error("预检异常清单入库失败，batchId = {}", batch.getId(), e);
        }
    }

    /**
     * 摘要 JSON 序列化（落 precheck_summary 列）。
     *
     * @param summary 预检摘要
     * @return JSON 串
     */
    public String toSummaryJson(Map<String, Object> summary) {
        return JSON.toJSONString(summary);
    }

    /**
     * 数值空安全转换。
     *
     * @param value 数据库数值
     * @return long 值
     */
    private long toLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }
}
