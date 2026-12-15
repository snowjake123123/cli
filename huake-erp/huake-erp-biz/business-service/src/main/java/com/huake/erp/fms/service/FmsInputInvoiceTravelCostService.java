package com.huake.erp.fms.service;

import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelOrderProductAndCostRespVo.CostRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import com.huake.erp.system.util.AmountUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 统一进项发票差旅源单的费用及本位币金额，供选单、生成和编辑刷新复用。
 *
 * @author 杨海生
 * @since 2026-10-20
 */
@Slf4j
@Service
public class FmsInputInvoiceTravelCostService {

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysExchangeRateService sysExchangeRateService;

    /**
     * 组装差旅费用，出差补助仅在带发票附件时进入收票费用。
     *
     * @param applies 差旅主单，金额和币别均以当前组织源单为准
     * @param items 按源单顺序查询的差旅费用
     * @return 带源单映射、原币及本位币金额的费用列表
     * @throws ServiceException 源单不存在或金额换算依据不完整
     */
    public List<CostRespVo> buildCosts(List<FmsExpenseApply> applies, List<FmsExpenseApplyTravelItem> items) {
        log.debug("开始组装进项差旅费用，源单数={}，费用数={}", applies.size(), items.size());
        Map<Long, FmsExpenseApply> applyMap = validateApplies(applies);
        if (items.isEmpty()) {
            return Collections.emptyList();
        }
        // 1. 附件批量加载，过滤规则与原生成、选单路径保持一致。
        List<Long> itemIds = items.stream().map(FmsExpenseApplyTravelItem::getItemId).toList();
        Map<Long, List<BizFileResp>> files = fileRelatedSearchService.getFullFileMapByObjId(itemIds, null);
        List<FmsExpenseApplyTravelItem> invoiceItems = items.stream().filter(item -> {
            if (!applyMap.containsKey(item.getApplyId())) {
                throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
            }
            return !"出差补助".equals(item.getItemTypeName())
                    || files.getOrDefault(item.getItemId(), Collections.emptyList()).stream().anyMatch(file ->
                    Objects.equals(file.getObjType(), Long.valueOf(FileObjTypeEnum.TRAVEL_EXPENSE_APPLY_INVOICE.getObjType())));
        }).toList();
        // 2. 仅缺记账依据且实际需要换算的源单，才批量读取历史牌价。
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        Set<Long> nonZeroApplyIds = invoiceItems.stream().filter(item -> requireAmount(item.getItemAmount()).signum() != 0)
                .map(FmsExpenseApplyTravelItem::getApplyId).collect(Collectors.toSet());
        Map<Long, CrossRateDetail> rates = loadHistoricalRates(applies, nonZeroApplyIds, baseCurrency);
        List<CostRespVo> costs = new ArrayList<>();
        for (FmsExpenseApplyTravelItem item : invoiceItems) {
            FmsExpenseApply apply = applyMap.get(item.getApplyId());
            CostRespVo cost = new CostRespVo();
            cost.setRelOrderId(item.getApplyId());
            cost.setCostId(item.getItemType());
            cost.setCostName(item.getItemTypeName());
            cost.setCostAmount(item.getItemAmount());
            cost.setCurrencyId(apply.getCurrencyId());
            cost.setCurrencyName(apply.getCurrencyName());
            cost.setBaseCurrencyCostAmount(convertAmount(apply, item.getItemAmount(), baseCurrency, rates));
            costs.add(cost);
        }
        log.debug("组装进项差旅费用完成，源单数={}，费用数={}", applies.size(), costs.size());
        return costs;
    }

    /**
     * 读取报销合计本位金额，避免将冲销借款后的应付净额用于收票额度。
     *
     * @param applies 差旅源单
     * @return 源单ID到报销合计本位币金额的映射
     * @throws ServiceException 源单或换算依据不完整
     */
    public Map<Long, BigDecimal> getBaseCurrencyTotals(List<FmsExpenseApply> applies) {
        validateApplies(applies);
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        Set<Long> nonZeroApplyIds = applies.stream()
                .filter(apply -> requireAmount(apply.getTotalReimbursement()).signum() != 0)
                .map(FmsExpenseApply::getApplyId).collect(Collectors.toSet());
        Map<Long, CrossRateDetail> rates = loadHistoricalRates(applies, nonZeroApplyIds, baseCurrency);
        Map<Long, BigDecimal> totals = new HashMap<>();
        for (FmsExpenseApply apply : applies) {
            totals.put(apply.getApplyId(), convertAmount(apply, apply.getTotalReimbursement(), baseCurrency, rates));
        }
        return totals;
    }

    /**
     * 校验源单归属和币别，不将缺失主单或币别解释成CNY。
     */
    private Map<Long, FmsExpenseApply> validateApplies(List<FmsExpenseApply> applies) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Map<Long, FmsExpenseApply> result = new HashMap<>();
        for (FmsExpenseApply apply : applies) {
            if (apply == null || !Objects.equals(apply.getOrgId(), simpleUser.getOrgId())
                    || !Objects.equals(apply.getBillType(), BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue())) {
                throw new ServiceException(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
            }
            if (StringUtils.isBlank(apply.getCurrencyName())) {
                throw new ServiceException(FmsErrorCode.FMS_INPUT_INVOICE_REL_CONTENT_ABNORMAL);
            }
            result.put(apply.getApplyId(), apply);
        }
        return result;
    }

    /**
     * 非零同号主单金额提供已记账比率，历史默认零值不能推导出有效汇率。
     */
    private boolean hasBookedRate(FmsExpenseApply apply) {
        BigDecimal original = apply.getTotalReimbursement();
        BigDecimal booked = apply.getTotalBaseCurrencyAmount();
        return original != null && booked != null && original.signum() != 0 && original.signum() == booked.signum();
    }

    /**
     * 缺记账比率时沿用提交日、创建日追溯及既有历史牌价回退，不能使用今天。
     */
    private Map<Long, CrossRateDetail> loadHistoricalRates(List<FmsExpenseApply> applies, Set<Long> nonZeroApplyIds,
                                                         String baseCurrency) {
        Map<Long, Date> dates = new HashMap<>();
        Map<String, Set<Date>> datesByCurrency = new HashMap<>();
        for (FmsExpenseApply apply : applies) {
            if (!nonZeroApplyIds.contains(apply.getApplyId()) || hasBookedRate(apply)
                    || baseCurrency.equalsIgnoreCase(apply.getCurrencyName())) {
                continue;
            }
            Date date = apply.getSubmitDate() == null ? apply.getCreateTime() : apply.getSubmitDate();
            if (date == null) {
                throw new ServiceException(FmsErrorCode.FMS_INPUT_INVOICE_REL_CONTENT_ABNORMAL);
            }
            dates.put(apply.getApplyId(), date);
            datesByCurrency.computeIfAbsent(apply.getCurrencyName(), key -> new HashSet<>()).add(date);
        }
        Map<Long, CrossRateDetail> result = new HashMap<>();
        if (!dates.isEmpty()) {
            Map<String, CrossRateDetail> rates = sysExchangeRateService.getCrossRates(datesByCurrency, baseCurrency);
            for (FmsExpenseApply apply : applies) {
                Date date = dates.get(apply.getApplyId());
                if (date != null) {
                    result.put(apply.getApplyId(), rates.get(apply.getCurrencyName() + "-" + DateUtil.formatDate(date)));
                }
            }
        }
        return result;
    }

    /**
     * 优先使用已重述报销合计的比率，乘后再除，避免七位汇率提前截断造成金额误差。
     */
    private BigDecimal convertAmount(FmsExpenseApply apply, BigDecimal amount, String baseCurrency,
                                     Map<Long, CrossRateDetail> rates) {
        requireAmount(amount);
        if (amount.signum() == 0 || baseCurrency.equalsIgnoreCase(apply.getCurrencyName())) {
            return amount;
        }
        if (hasBookedRate(apply)) {
            if (amount.compareTo(apply.getTotalReimbursement()) == 0) {
                return apply.getTotalBaseCurrencyAmount();
            }
            return AmountUtil.formatMultiply(amount.multiply(apply.getTotalBaseCurrencyAmount())
                    .divide(apply.getTotalReimbursement(), 7, RoundingMode.DOWN));
        }
        CrossRateDetail rate = rates.get(apply.getApplyId());
        if (rate == null || rate.getFromToCny() == null || rate.getFromToCny().signum() <= 0
                || rate.getToToCny() == null || rate.getToToCny().signum() <= 0) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_RATE_NOT_FOUND);
        }
        return AmountUtil.formatMultiply(amount.multiply(rate.getFromToCny()).divide(rate.getToToCny(), 7, RoundingMode.DOWN));
    }

    /**
     * 缺金额属于源单异常，不按零处理。
     */
    private BigDecimal requireAmount(BigDecimal amount) {
        if (amount == null) {
            throw new ServiceException(FmsErrorCode.FMS_INPUT_INVOICE_REL_CONTENT_ABNORMAL);
        }
        return amount;
    }
}
