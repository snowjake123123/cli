package com.huake.erp.fms.service;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.MBaseDataService;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 收款家族的原币兑本位币汇率及金额计算，复用原事务内的写入流程。
 *
 * @author 杨海生
 * @since 2026-10-20
 */
@Service
@Slf4j
public class FmsCollectionAmountService {

    @Resource
    private SysExchangeRateService sysExchangeRateService;
    @Resource
    private MBaseDataService mBaseDataService;

    /**
     * 保存认领单时使用请求汇率计算派生金额；输入未变的历史金额保持原值。
     *
     * @param claim 本次保存的完整主单
     * @param before 修改前主单，新建为空
     * @param relates 请求明细，仅处理新增或原有可操作明细
     * @param oldRelates 原有可操作明细
     * @throws ServiceException 币别、组织、汇率或日期依据无效
     */
    public void prepareClaim(FmsCollectionClaim claim, FmsCollectionClaim before,
                             List<FmsCollectionClaimRelate> relates, List<FmsCollectionClaimRelate> oldRelates) {
        log.debug("校准收款金额，orderId={}, rows={}", claim.getOrderId(), relates.size());
        // 1. 校验组织、币别和请求汇率，不按日期重取或替换页面汇率。
        checkOwner(claim);
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        Map<Long, MBaseData> currencies = currencyMap();
        claim.setCurrencyName(currencyName(claim.getCurrencyId(), currencies));
        requiredRate(claim.getCurrentRate());
        Map<Long, FmsCollectionClaimRelate> oldMap = oldRelates.stream()
                .collect(Collectors.toMap(FmsCollectionClaimRelate::getId, Function.identity()));
        List<FmsCollectionClaimRelate> writable = relates.stream()
                .filter(row -> before == null || !JHLongUtil.isNotNullOrZero(row.getId()) || oldMap.containsKey(row.getId())).toList();
        BigDecimal oldRate = before == null ? null : before.getCurrentRate();
        boolean sameHead = before != null && Objects.equals(before.getCurrencyId(), claim.getCurrencyId())
                && Objects.equals(factDate(before), factDate(claim));

        // 2. 主单和可操作明细均按各自传入的汇率计算，不区分自动或人工改率。
        if (sameHead && before.getReceivedAmountCNY() != null && same(claim.getCurrentRate(), oldRate)
                && same(claim.getArrivalAmount(), before.getArrivalAmount())) {
            claim.setReceivedAmountCNY(before.getReceivedAmountCNY());
        } else {
            claim.setReceivedAmountCNY(toBase(claim.getArrivalAmount(), claim.getCurrentRate()));
        }
        MBaseData base = currencies.values().stream().filter(c -> baseCurrency.equals(c.getEnName())).findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.COLLECTION_CURRENCY_INVALID));
        for (FmsCollectionClaimRelate row : writable) {
            row.setCurrencyName(currencyName(row.getCurrencyId(), currencies));
            requiredRate(row.getCurrentRate());
            FmsCollectionClaimRelate old = oldMap.get(row.getId());
            boolean sameFact = sameHead && old != null && Objects.equals(old.getCurrencyId(), row.getCurrencyId());
            if (sameFact && old.getExchangeSettlementAmount() != null && same(row.getCurrentRate(), old.getCurrentRate())
                    && same(row.getRemittanceAmount(), old.getRemittanceAmount())) {
                row.setExchangeSettlementAmount(old.getExchangeSettlementAmount());
            } else {
                row.setExchangeSettlementAmount(toBase(row.getRemittanceAmount(), row.getCurrentRate()));
            }
            if (sameFact && old.getTroubleCharge() != null && same(row.getCurrentRate(), old.getCurrentRate())
                    && same(row.getForeignExchangeCollectionFee(), old.getForeignExchangeCollectionFee())
                    && same(row.getForeignExchangeSettlementFee(), old.getForeignExchangeSettlementFee())
                    && same(row.getExchangeSettlementRate(), old.getExchangeSettlementRate())) {
                row.setTroubleCharge(old.getTroubleCharge());
            } else {
                calculateFee(row);
            }
            row.setExchangeGainOrLoss(row.getRealIncomeAmount() == null || row.getExchangeSettlementAmount() == null
                    ? null : settingAmountFormat(row.getExchangeSettlementAmount().subtract(row.getRealIncomeAmount())));
            row.setStandardCurrencyId(base.getBaseDataId());
            row.setStandardCurrencyName(baseCurrency);
        }
        log.debug("收款金额校准完成，orderId={}, rows={}", claim.getOrderId(), writable.size());
    }

    /**
     * 手工收款只重算到账派生金额，人工录入的本位币实收和手续费保持原单位。
     *
     * @param claim 本次主单
     * @param before 原主单，新建为空
     * @throws ServiceException 组织、币别、日期或汇率无效
     */
    public void prepareReceipt(FmsCollectionClaim claim, FmsCollectionClaim before) {
        checkOwner(claim);
        claim.setCurrencyName(currencyName(claim.getCurrencyId(), currencyMap()));
        if (before != null && Objects.equals(before.getCurrencyId(), claim.getCurrencyId())
                && Objects.equals(factDate(before), factDate(claim)) && same(before.getArrivalAmount(), claim.getArrivalAmount())) {
            claim.setCurrentRate(before.getCurrentRate());
            claim.setReceivedAmountCNY(before.getReceivedAmountCNY());
            return;
        }
        String base = OrgBaseCurrencyContext.currentBaseCurrency();
        Date date = factDate(claim);
        Map<String, Set<Date>> dates = new HashMap<>();
        dates.put(claim.getCurrencyName(), Set.of(date));
        Map<String, CrossRateDetail> rates = sysExchangeRateService.getCrossRates(dates, base);
        claim.setCurrentRate(rate(rates, claim.getCurrencyName(), date));
        claim.setReceivedAmountCNY(toBase(claim.getArrivalAmount(), claim.getCurrentRate()));
    }

    /**
     * 沿用页面手续费公式，两项分别计算，缺少费用或汇率的项按零计。
     *
     * @param row 原明细及本次费用输入
     */
    public void calculateFee(FmsCollectionClaimRelate row) {
        BigDecimal collectionFee = zero(row.getForeignExchangeCollectionFee()).multiply(zero(row.getCurrentRate()));
        BigDecimal settlementFee = zero(row.getForeignExchangeSettlementFee()).multiply(zero(row.getExchangeSettlementRate()));
        row.setTroubleCharge(settingAmountFormat(collectionFee.add(settlementFee)));
        row.setExchangeGainOrLoss(row.getRealIncomeAmount() == null || row.getExchangeSettlementAmount() == null
                ? null : settingAmountFormat(row.getExchangeSettlementAmount().subtract(row.getRealIncomeAmount())));
    }

    /**
     * 部分生成或红冲沿原单到账金额归属计算；混币按本位权重分摊，不强制各行估值等于主单估值。
     *
     * @param source 原单当前金额
     * @param allRows 原单全部明细，含作废行
     * @param selected 本次选中明细
     * @param target 接收本次正向金额的主单
     * @throws ServiceException 原到账金额无法可靠归属
     */
    public void copyArrivalPart(FmsCollectionClaim source, List<FmsCollectionClaimRelate> allRows,
                                List<FmsCollectionClaimRelate> selected, FmsCollectionClaim target) {
        checkOwner(source);
        // 同币到账按原币面额归属，行人工估值率不同不应改变实际到账本金。
        boolean sameCurrency = JHLongUtil.isNotNullOrZero(source.getCurrencyId())
                && allRows.stream().allMatch(row -> Objects.equals(source.getCurrencyId(), row.getCurrencyId()));
        BigDecimal total = allRows.stream().map(row -> arrivalWeight(row, sameCurrency)).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal part = selected.stream().map(row -> arrivalWeight(row, sameCurrency)).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (source.getArrivalAmount() == null || total.signum() <= 0 || part.signum() < 0 || part.compareTo(total) > 0
                || (sameCurrency && !same(settingAmountFormat(total), settingAmountFormat(source.getArrivalAmount())))
                || source.getReceivedAmountCNY() == null) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }
        target.setArrivalAmount(part.compareTo(total) == 0 ? source.getArrivalAmount()
                : settingAmountFormat(source.getArrivalAmount().multiply(part).divide(total, 7, RoundingMode.DOWN)));
        target.setReceivedAmountCNY(part.compareTo(total) == 0 ? source.getReceivedAmountCNY()
                : settingAmountFormat(source.getReceivedAmountCNY().multiply(part).divide(total, 7, RoundingMode.DOWN)));
    }

    /**
     * 最后一次红冲直接冲减原单加历史红单的剩余额，避免尾差或跨日重估。
     *
     * @param source 原收款单
     * @param previousRedBills 已存在的有效红单
     * @param target 本次红单
     * @throws ServiceException 剩余额不合法
     */
    public void reverseRemaining(FmsCollectionClaim source, List<FmsCollectionClaim> previousRedBills, FmsCollectionClaim target) {
        checkOwner(source);
        BigDecimal arrival = source.getArrivalAmount();
        BigDecimal base = source.getReceivedAmountCNY();
        if (arrival == null || base == null) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }
        for (FmsCollectionClaim red : previousRedBills) {
            if (red.getArrivalAmount() == null || red.getReceivedAmountCNY() == null) {
                throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
            }
            arrival = arrival.add(red.getArrivalAmount());
            base = base.add(red.getReceivedAmountCNY());
        }
        if (arrival.signum() < 0 || base.signum() < 0) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }
        target.setArrivalAmount(arrival.negate());
        target.setReceivedAmountCNY(base.negate());
    }

    /**
     * 将手工收款明细币别标识设置为当前组织本位币，金额输入保持原单位。
     *
     * @param rows 完整收款明细
     * @throws ServiceException 本位币主数据缺失
     */
    public void stampBaseCurrency(List<FmsCollectionClaimRelate> rows) {
        String currency = OrgBaseCurrencyContext.currentBaseCurrency();
        MBaseData base = currencyMap().values().stream().filter(data -> currency.equals(data.getEnName())).findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.COLLECTION_CURRENCY_INVALID));
        rows.forEach(row -> {
            row.setStandardCurrencyId(base.getBaseDataId());
            row.setStandardCurrencyName(currency);
        });
    }

    /**
     * 同币按到账原币归属，混币沿原快照核对；出口及跨境包含收汇手续费。
     */
    private BigDecimal arrivalWeight(FmsCollectionClaimRelate row, boolean sameCurrency) {
        BigDecimal amount = row.getRemittanceAmount();
        if (amount == null || amount.signum() < 0) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }
        if (Objects.equals(row.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                || Objects.equals(row.getSourceOrderType(), BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())) {
            amount = amount.add(zero(row.getForeignExchangeCollectionFee()));
        }
        return sameCurrency ? amount : baseAmount(amount, row.getCurrentRate());
    }

    private Map<Long, MBaseData> currencyMap() {
        return mBaseDataService.list(new LambdaQueryWrapper<MBaseData>()
                        .eq(MBaseData::getBaseDataType, "CURRENCY").eq(MBaseData::getIsBuildIn, Boolean.TRUE)).stream()
                .collect(Collectors.toMap(MBaseData::getBaseDataId, Function.identity()));
    }

    private String currencyName(Long id, Map<Long, MBaseData> currencies) {
        MBaseData currency = currencies.get(id);
        if (currency == null || StringUtils.isBlank(currency.getEnName())) {
            throw new ServiceException(FmsErrorCode.COLLECTION_CURRENCY_INVALID);
        }
        return currency.getEnName();
    }

    private BigDecimal rate(Map<String, CrossRateDetail> rates, String currency, Date date) {
        CrossRateDetail detail = rates.get(currency + "-" + DateUtil.formatDate(date));
        return requiredRate(detail == null ? null : detail.getCrossRate());
    }

    private Date factDate(FmsCollectionClaim claim) {
        Date date = claim.getReceiveDate() == null ? claim.getCreateTime() : claim.getReceiveDate();
        if (date == null) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }
        return DateUtil.beginOfDay(date);
    }

    /**
     * 校验收款单所属组织和租户，供费用编辑及分摊复用。
     *
     * @param claim 数据库中的完整主单
     * @throws ServiceException 当前用户与单据归属不一致
     */
    public void checkOwner(FmsCollectionClaim claim) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || !Objects.equals(simpleUser.getOrgId(), claim.getOrgId())
                || JHLongUtil.isNotNullOrZero(claim.getTenantId()) && !Objects.equals(simpleUser.getTenantId(), claim.getTenantId())) {
            throw new ServiceException(FmsErrorCode.FORBID_EDIT_OTHER_ORDER);
        }
    }

    /**
     * 原币金额直接乘原币兑本位币汇率，沿用既有金额格式。
     */
    private BigDecimal toBase(BigDecimal amount, BigDecimal fixedRate) {
        return amount == null ? null : settingAmountFormat(baseAmount(amount, fixedRate));
    }

    private BigDecimal baseAmount(BigDecimal amount, BigDecimal fixedRate) {
        return amount == null || amount.signum() == 0 ? BigDecimal.ZERO : amount.multiply(requiredRate(fixedRate));
    }

    private BigDecimal requiredRate(BigDecimal rate) {
        if (rate == null || rate.signum() <= 0) {
            throw new ServiceException(FmsErrorCode.COLLECTION_AMOUNT_BASIS_INVALID);
        }
        return rate;
    }

    private boolean same(BigDecimal left, BigDecimal right) {
        return left == null ? right == null : right != null && left.compareTo(right) == 0;
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
