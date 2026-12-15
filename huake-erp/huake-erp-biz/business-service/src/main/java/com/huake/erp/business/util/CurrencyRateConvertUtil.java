package com.huake.erp.business.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.enums.CountryCurrencyEnum;
import com.huake.erp.business.service.BizExchangeRateService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import com.huake.erp.system.util.AmountUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 币别汇率汇算工具类。
 * 目标币语义 = 当前组织本位币（GGXM-2285）：本位币 = CNY 的组织换算行为与历史完全一致；
 * 非 CNY 本位时按"CNY 中转两跳"换算（源币金额 × rate(源币→CNY) ÷ rate(本位币→CNY)）。
 * 提交快照保存原币兑本位币的交叉率，固定快照换算直接相乘。
 *
 * @author xiaokang
 * @since 2023-07-17
 */
@Slf4j
public final class CurrencyRateConvertUtil {

    private CurrencyRateConvertUtil() {
    }

    private static BizExchangeRateService getRateService() {
        return SpringUtil.getBean("bizExchangeRateService");
    }

    private static SysExchangeRateService getSysRateService() {
        return SpringUtil.getBean("sysExchangeRateService");
    }

    /**
     * 当前组织本位币英文简称；上下文或配置不可用时抛错，见 {@link OrgBaseCurrencyContext}。
     */
    private static String currentBaseCurrency() {
        return OrgBaseCurrencyContext.currentBaseCurrency();
    }

    /**
     * CNY 金额两跳转本位币金额（÷ rate(本位币→CNY)，7 位中间精度后按小数位设置格式化）。
     * 本位币汇率缺失或非正数时阻断换算，避免写入错误金额。
     *
     * @param cnyAmount    CNY 金额
     * @param rateMap      实时外币兑 CNY 牌价
     * @param baseCurrency 当前组织本位币
     * @return 按现有精度规则换算后的本位币金额
     * @throws ServiceException 本位币汇率不可用
     */
    private static BigDecimal convertCnyToBase(BigDecimal cnyAmount, Map<String, BigDecimal> rateMap, String baseCurrency) {
        BigDecimal baseRate = rateMap.get(baseCurrency);
        if (Objects.isNull(baseRate) || baseRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(BusinessCenterErrorCode.E39546);
        }
        return AmountUtil.formatMultiply(AmountUtil.divideSevenPlaces(cnyAmount, baseRate));
    }

    /**
     * 币别汇率汇算：源币别 -> 当前组织本位币，所需汇率不可用时阻断换算。
     *
     * @param sourceCurrency 源币别
     * @param sourceAmount   源金额
     * @return #{@link BigDecimal} 转换后的目标币别金额
     * @throws ServiceException 入参非法，或所需外币汇率缺失、为空或非正数
     */
    public static BigDecimal convert(String sourceCurrency, BigDecimal sourceAmount) {
        if (StringUtils.isBlank(sourceCurrency)) {
            throw new ServiceException(BusinessCenterErrorCode.E39479);
        }
        if (Objects.isNull(sourceAmount)) {
            throw new ServiceException(BusinessCenterErrorCode.E39480);
        }
        if (sourceAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        SupportCurrencyEnum currencyEnum = SupportCurrencyEnum.parseValueByEnName(sourceCurrency);
        String baseCurrency = currentBaseCurrency();
        if (baseCurrency.equals(currencyEnum.getCurrencyNameEn())) {
            return sourceAmount;
        }
        // 获取同一份实时牌价；空表沿用现有同步一次的策略
        Map<String, BigDecimal> rateMap = getSysRateService().getRateMap();
        if (CollUtil.isEmpty(rateMap)) {
            rateMap = getSysRateService().getRateMap(true);
        }
        // 牌价表不保存 CNY 行，源币为 CNY 时恒等汇率固定为 1
        BigDecimal sourceRate = SupportCurrencyEnum.CNY.equals(currencyEnum)
                ? BigDecimal.ONE : rateMap.get(currencyEnum.getCurrencyNameEn());
        if (Objects.isNull(sourceRate) || sourceRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(BusinessCenterErrorCode.E39546);
        }
        if (SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(baseCurrency)) {
            return AmountUtil.formatMultiply(sourceAmount, sourceRate);
        }
        return convertCnyToBase(AmountUtil.multiplySevenPlaces(sourceAmount, sourceRate), rateMap, baseCurrency);
    }

    /**
     * 预览换算：源币别 -> 当前组织本位币，所需汇率不可用时返回 null（前端展示"-"）。
     *
     * @param sourceCurrency 源币别
     * @param sourceAmount   源金额
     * @return 转换后的本位币金额；所需外币汇率缺失、为空或非正数时返回 null
     * @throws ServiceException 入参非法
     */
    public static BigDecimal newRuleConvert(String sourceCurrency, BigDecimal sourceAmount) {
        if (StringUtils.isBlank(sourceCurrency)) {
            throw new ServiceException(BusinessCenterErrorCode.E39479);
        }
        if (Objects.isNull(sourceAmount)) {
            throw new ServiceException(BusinessCenterErrorCode.E39480);
        }
        if (sourceAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        SupportCurrencyEnum currencyEnum = SupportCurrencyEnum.parseValueByEnName(sourceCurrency);
        String baseCurrency = currentBaseCurrency();
        if (baseCurrency.equals(currencyEnum.getCurrencyNameEn())) {
            return sourceAmount;
        }
        // 获取汇率数据
        Map<String, BigDecimal> rateMap = getSysRateService().getRateMap();
        // 汇率默认是外币对人民币
        if (CollUtil.isEmpty(rateMap)) {
            rateMap = getSysRateService().getRateMap(true);
        }
        // 牌价表不保存 CNY 行，源币为 CNY 时恒等汇率固定为 1
        BigDecimal sourceRate = SupportCurrencyEnum.CNY.equals(currencyEnum)
                ? BigDecimal.ONE : rateMap.get(currencyEnum.getCurrencyNameEn());
        if (Objects.isNull(sourceRate) || sourceRate.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        if (SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(baseCurrency)) {
            return AmountUtil.formatMultiply(sourceAmount, sourceRate);
        }
        // 预览的源、目标汇率统一允许返回空值，保存调用使用严格换算
        BigDecimal baseRate = rateMap.get(baseCurrency);
        if (Objects.isNull(baseRate) || baseRate.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        return convertCnyToBase(AmountUtil.multiplySevenPlaces(sourceAmount, sourceRate), rateMap, baseCurrency);
    }

    /**
     * 根据原币兑组织本位币的固定快照换算，已提交订单不再经过 CNY 二次折算。
     *
     * @param sourceCurrency 源币别
     * @param sourceAmount   源金额
     * @param fixedRate      原币兑本位币的固定汇率，为空时使用严格实时换算
     * @return #{@link BigDecimal} 转换后的目标币别金额
     * @throws ServiceException 入参非法，或换算所需汇率不可用
     */
    public static BigDecimal newRuleConvertByFixedRate(String sourceCurrency, BigDecimal sourceAmount,
                                                      BigDecimal fixedRate) {
        if (ObjectUtil.isNotNull(fixedRate)) {
            if (StringUtils.isBlank(sourceCurrency)) {
                throw new ServiceException(BusinessCenterErrorCode.E39479);
            }
            if (Objects.isNull(sourceAmount)) {
                throw new ServiceException(BusinessCenterErrorCode.E39480);
            }
            if (sourceAmount.compareTo(BigDecimal.ZERO) == 0) {
                return BigDecimal.ZERO;
            }
            SupportCurrencyEnum currencyEnum = SupportCurrencyEnum.parseValueByEnName(sourceCurrency);
            String baseCurrency = currentBaseCurrency();
            if (baseCurrency.equals(currencyEnum.getCurrencyNameEn())) {
                return sourceAmount;
            }
            if (fixedRate.signum() <= 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39546);
            }
            return AmountUtil.formatMultiply(sourceAmount, fixedRate);
        }
        // 保存链路不能回退到可空预览，缺实时汇率时必须阻断保存
        return convert(sourceCurrency, sourceAmount);
    }

    /**
     * 批量解析费用原币兑组织本位币汇率；费用与主单同币时保留提交快照。
     *
     * @param sourceCurrencies 费用源币别集合
     * @param fixedCurrency 主单快照对应的币别
     * @param fixedRate 主单原币兑组织本位币的提交快照
     * @param rateDate 原估值日期
     * @return 币别英文简称到本位币汇率的映射
     * @throws ServiceException 原估值日期缺失或历史牌价不可用
     */
    public static Map<String, BigDecimal> getFixedCurrencyRates(Set<String> sourceCurrencies, String fixedCurrency,
                                                           BigDecimal fixedRate, Date rateDate) {
        if (fixedRate == null || CollUtil.isEmpty(sourceCurrencies)) {
            return Collections.emptyMap();
        }
        Map<String, BigDecimal> result = new HashMap<>();
        String fixedCurrencyName = normalizeCurrency(fixedCurrency);
        if (fixedCurrencyName != null) {
            result.put(fixedCurrencyName, fixedRate);
        }
        String baseCurrency = normalizeCurrency(currentBaseCurrency());
        result.put(baseCurrency, BigDecimal.ONE);
        Set<String> currenciesToQuery = sourceCurrencies.stream()
                .filter(StringUtils::isNotBlank)
                .map(CurrencyRateConvertUtil::normalizeCurrency)
                .filter(currency -> !currency.equals(fixedCurrencyName))
                .filter(currency -> !currency.equals(baseCurrency))
                .collect(Collectors.toSet());
        if (currenciesToQuery.isEmpty()) {
            return result;
        }
        if (rateDate == null) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_RATE_NOT_FOUND);
        }

        Map<String, Set<Date>> rateDatesByCurrency = new HashMap<>();
        currenciesToQuery.forEach(currency -> rateDatesByCurrency.put(currency, Collections.singleton(rateDate)));
        Map<String, CrossRateDetail> rateDetails = getSysRateService().getCrossRates(rateDatesByCurrency,
                baseCurrency);
        String dateKey = DateUtil.formatDate(rateDate);
        currenciesToQuery.forEach(currency -> {
            CrossRateDetail detail = rateDetails.get(currency + "-" + dateKey);
            if (detail == null) {
                throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_RATE_NOT_FOUND);
            }
            result.put(currency, detail.getFromToCny().divide(detail.getToToCny(), 6, RoundingMode.HALF_UP));
        });
        return result;
    }

    /**
     * 从预取结果中解析指定费用原币兑本位币的汇率。
     *
     * @param rateMap 已预取的本位币汇率
     * @param sourceCurrency 费用源币别
     * @return 指定币别对应的汇率；币别缺失时返回null，由原换算校验处理
     */
    public static BigDecimal getFixedCurrencyRate(Map<String, BigDecimal> rateMap, String sourceCurrency) {
        return rateMap.get(normalizeCurrency(sourceCurrency));
    }

    private static String normalizeCurrency(String currency) {
        return StringUtils.isBlank(currency) ? null : currency.toUpperCase(Locale.ROOT);
    }

    /**
     * 获取原币兑当前组织本位币的实时汇率，按数据库六位精度冻结提交快照。
     *
     * @param sourceCurrency 源币别
     * @return #{@link BigDecimal} 实时汇率
     */
    public static BigDecimal getCurrencyRate(String sourceCurrency) {
        if (StringUtils.isBlank(sourceCurrency)) {
            throw new ServiceException(BusinessCenterErrorCode.E39479);
        }
        SupportCurrencyEnum currencyEnum = SupportCurrencyEnum.parseValueByEnName(sourceCurrency);
        String baseCurrency = currentBaseCurrency();
        if (baseCurrency.equals(currencyEnum.getCurrencyNameEn())) {
            return BigDecimal.ONE;
        }
        Map<String, BigDecimal> rateMap = getSysRateService().getRateMap();
        if (CollUtil.isEmpty(rateMap)) {
            rateMap = getSysRateService().getRateMap(true);
        }
        BigDecimal sourceRate = SupportCurrencyEnum.CNY.equals(currencyEnum)
                ? BigDecimal.ONE : rateMap.get(currencyEnum.getCurrencyNameEn());
        BigDecimal baseRate = SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(baseCurrency)
                ? BigDecimal.ONE : rateMap.get(baseCurrency);
        if (sourceRate != null && sourceRate.signum() > 0 && baseRate != null && baseRate.signum() > 0) {
            BigDecimal rate = sourceRate.divide(baseRate, 6, RoundingMode.HALF_UP);
            if (rate.signum() > 0) {
                return rate;
            }
        }
        log.error("getCurrencyRate failed! sourceCurrency = {}, date = {}", sourceCurrency, new Date());
        throw new ServiceException(BusinessCenterErrorCode.E39546);
    }

    /**
     * 当前组织本位币转换其他币别。
     *
     * @param sourceCurrency 转换的币别
     * @param sourceAmount   本位币金额
     * @return #{@link BigDecimal} 转换后的目标币别金额
     */
    public static BigDecimal convertMultiCurrency(String sourceCurrency, BigDecimal sourceAmount) {
        if (ObjectUtil.hasNull(sourceCurrency, sourceAmount)) {
            throw new ServiceException(BusinessCenterErrorCode.E39481);
        }
        if (sourceAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        SupportCurrencyEnum currencyEnum = SupportCurrencyEnum.parseValueByEnName(sourceCurrency);
        String baseCurrency = currentBaseCurrency();
        if (baseCurrency.equals(currencyEnum.getCurrencyNameEn())) {
            return sourceAmount;
        }
        // 获取汇率数据
        Map<String, BigDecimal> rateMap = getSysRateService().getRateMap();
        // 汇率默认是外币对人民币（表内无 CNY 行）；目标币为 CNY 时按恒等牌价 1 折算，避免除零
        BigDecimal sourceRate = SupportCurrencyEnum.CNY.equals(currencyEnum)
                ? BigDecimal.ONE : rateMap.getOrDefault(currencyEnum.getCurrencyNameEn(), BigDecimal.ZERO);
        if (SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(baseCurrency)) {
            return AmountUtil.formatDivide(sourceAmount, sourceRate);
        }
        BigDecimal baseRate = rateMap.get(baseCurrency);
        if (Objects.isNull(baseRate) || baseRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_RATE_UNAVAILABLE);
        }
        return AmountUtil.formatDivide(AmountUtil.multiplySevenPlaces(sourceAmount, baseRate), sourceRate);
    }

    /**
     * CNY 固定口径金额转换其他币别（GGXM-2285：产品价格档案等按 CNY 口径维护的数据换算目标币别）。
     * 目标币别为 CNY 时恒等返回；非 CNY 目标按目标币对 CNY 牌价折算（CNY 口径 ÷ rate(目标币→CNY)）。
     * 本位币 = CNY 的组织与历史换算行为一致。
     *
     * @param targetCurrency 目标币别
     * @param cnyAmount      CNY 口径金额
     * @return #{@link BigDecimal} 转换后的目标币别金额
     */
    public static BigDecimal convertCnyToCurrency(String targetCurrency, BigDecimal cnyAmount) {
        if (StringUtils.isBlank(targetCurrency)) {
            throw new ServiceException(BusinessCenterErrorCode.E39479);
        }
        if (Objects.isNull(cnyAmount)) {
            throw new ServiceException(BusinessCenterErrorCode.E39480);
        }
        if (cnyAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        SupportCurrencyEnum currencyEnum = SupportCurrencyEnum.parseValueByEnName(targetCurrency);
        if (SupportCurrencyEnum.CNY.equals(currencyEnum)) {
            return cnyAmount;
        }
        // 获取汇率数据（外币对 CNY）
        Map<String, BigDecimal> rateMap = getSysRateService().getRateMap();
        if (CollUtil.isEmpty(rateMap)) {
            rateMap = getSysRateService().getRateMap(true);
        }
        BigDecimal targetRate = rateMap.get(currencyEnum.getCurrencyNameEn());
        if (Objects.isNull(targetRate) || targetRate.compareTo(BigDecimal.ZERO) <= 0) {
            log.error("convertCnyToCurrency failed! targetCurrency = {}, date = {}", targetCurrency, new Date());
            throw new ServiceException(BusinessCenterErrorCode.E39546);
        }
        return AmountUtil.formatDivide(cnyAmount, targetRate);
    }

    /**
     * 历史价格报表批量两跳换算（GGXM-2285）：原币金额 × rate(原币→CNY, 业务日期) ÷ rate(本位币→CNY, 业务日期)。
     * 与逐条查询版 {@link #convert} 的区别：牌价由调用方批量预查（listBySubmitDateAndCurrency 的
     * 币别-日期缓存 map）传入，报表逐行换算不产生 N+1 查询。
     * 降级口径：原币为 CNY 或币别无效时金额视作 CNY 口径；原币当日无牌价时原值直返；
     * 本位币为 CNY 时恒等；本位币当日无牌价时返回 CNY 口径金额（warn）。
     *
     * @param currencyName 原币英文简称
     * @param amount       原币金额（字符串形态，报表 VO 惯用；空返回 0）
     * @param submitDate   业务日期
     * @param sdf          日期格式化（与 rateMap key 构造规则一致，由调用方持有）
     * @param rateMap      牌价缓存（key：币别 + "-" + sdf 格式化日期）
     * @param baseCurrency 本位币英文简称
     * @return 本位币口径金额
     */
    public static BigDecimal convertToBaseWithRateMap(String currencyName, String amount, Date submitDate,
                                                      SimpleDateFormat sdf, Map<String, BigDecimal> rateMap,
                                                      String baseCurrency) {
        if (amount == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal cnyAmount;
        if (SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(currencyName)) {
            cnyAmount = new BigDecimal(amount);
        } else if (SupportCurrencyEnum.checkValueWithEn(currencyName)) {
            BigDecimal rate = rateMap.get(currencyName + "-" + sdf.format(submitDate));
            // 缺牌价时原值直返（视作 CNY 口径），与第二跳降级语义一致
            cnyAmount = rate == null ? new BigDecimal(amount)
                    : AmountUtil.formatMultiply(new BigDecimal(amount), rate);
        } else {
            log.warn("币别不存在: {}", currencyName);
            cnyAmount = new BigDecimal(amount);
        }
        return divideByBaseRate(cnyAmount, baseCurrency, submitDate, sdf, rateMap);
    }

    /**
     * CNY 口径金额按本位币当日牌价折为第二跳（批量牌价缓存版）；
     * 本位币为 CNY 或当日无牌价时原值返回（warn 降级）。
     */
    private static BigDecimal divideByBaseRate(BigDecimal cnyAmount, String baseCurrency, Date submitDate,
                                               SimpleDateFormat sdf, Map<String, BigDecimal> rateMap) {
        if (SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(baseCurrency)) {
            return cnyAmount;
        }
        BigDecimal baseRate = rateMap.get(baseCurrency + "-" + sdf.format(submitDate));
        if (baseRate == null || baseRate.signum() <= 0) {
            log.warn("本位币{}在{}无牌价，历史价格本位金额降级为CNY口径", baseCurrency, sdf.format(submitDate));
            return cnyAmount;
        }
        return cnyAmount.divide(baseRate, 7, RoundingMode.HALF_UP);
    }

    /**
     * 币别汇率汇算
     *
     * @param sourceCurrency 源币别
     * @param sourceAmount   源金额
     * @return #{@link BigDecimal} 转换后的目标币别金额
     */
    @Deprecated(since = "v3.3.0")
    public static BigDecimal convertBack(String sourceCurrency, BigDecimal sourceAmount) {
        if (ObjectUtil.hasNull(sourceCurrency, sourceAmount)) {
            throw new ServiceException(BusinessCenterErrorCode.E39481);
        }
        if (sourceAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        CountryCurrencyEnum currencyEnum = CountryCurrencyEnum.parseValueByEnName(sourceCurrency);
        if (CountryCurrencyEnum.CNY.equals(currencyEnum)) {
            return sourceAmount;
        }
        // 获取汇率数据
        Map<String, BigDecimal> rateMap = getRateService().getRateMap();
        // 汇率默认是外币对人民币
        BigDecimal sourceRate = rateMap.getOrDefault(currencyEnum.getCurrencyNameEn(), BigDecimal.ZERO);
        return AmountUtil.formatMultiply(sourceAmount, sourceRate);
    }

    /**
     * 人民币转换其他币别
     *
     * @param sourceCurrency 转换的币别
     * @param sourceAmount   人民币金额
     * @return #{@link BigDecimal} 转换后的目标币别金额
     */
    @Deprecated(since = "v3.3.0")
    public static BigDecimal convertMultiCurrencyBack(String sourceCurrency, BigDecimal sourceAmount) {
        if (ObjectUtil.hasNull(sourceCurrency, sourceAmount)) {
            throw new ServiceException(BusinessCenterErrorCode.E39481);
        }
        if (sourceAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        CountryCurrencyEnum currencyEnum = CountryCurrencyEnum.parseValueByEnName(sourceCurrency);
        if (CountryCurrencyEnum.CNY.equals(currencyEnum)) {
            return sourceAmount;
        }
        // 获取汇率数据
        Map<String, BigDecimal> rateMap = getRateService().getRateMap();
        // 汇率默认是外币对人民币
        BigDecimal sourceRate = rateMap.getOrDefault(currencyEnum.getCurrencyNameEn(), BigDecimal.ZERO);
        return AmountUtil.formatDivide(sourceAmount, sourceRate);
    }


    /**
     * 批量转换币别：按提交日期将源币别金额换算为当前组织本位币金额。
     * 本位币 = CNY 时与历史行为一致；非 CNY 本位按"源币→CNY→本位币"两跳，
     * 第二跳汇率按业务日期查询并沿用最近一次非空回退口径（C-01）。
     *
     * @param list                 需要转换的集合
     * @param currencyFunc         获取币别的方法
     * @param amountFunc           获取金额的方法
     * @param dateFunc             获取提交日期
     * @param currencyNameDateFunc 获取币别+日期信息 用户后面获取汇率做准备
     * @param consumerAmount       设置转换后的金额的方法
     * @param <T>                  集合类型
     */
    public static <T> void batchConvertCurrency(List<T> list, Function<T, String> currencyFunc,
                                                Function<T, BigDecimal> amountFunc,
                                                Function<T, Date> dateFunc,
                                                Function<T, String> currencyNameDateFunc,
                                                BiConsumer<T, BigDecimal> consumerAmount) {
        if (CollUtil.isEmpty(list)) {
            return;
        }

        String baseCurrency = currentBaseCurrency();
        String cnyCurrency = SupportCurrencyEnum.CNY.getCurrencyNameEn();
        Map<String, BigDecimal> rateMap = new HashMap<>();
        // 需要获取的币别信息
        Set<String> currencyNameSet = new HashSet<>();
        // 需要获取的日期
        Set<Date> dateSet = new HashSet<>();
        for (T t : list) {
            if (ObjectUtil.hasNull(amountFunc.apply(t), dateFunc.apply(t))) {
                log.error("订单金额或提交日期转换数据转换异常 参数有误: 数据：{}", JSON.toJSONString(t));
                throw new ServiceException(BusinessCenterErrorCode.E39481);
            }
            if (StringUtils.isBlank(currencyFunc.apply(t))
                    || baseCurrency.equals(currencyFunc.apply(t))) {
                continue;
            }
            // CNY 行无需查询自身汇率，但其业务日期参与本位币第二跳汇率查询
            if (!cnyCurrency.equals(currencyFunc.apply(t))) {
                currencyNameSet.add(currencyFunc.apply(t));
            }
            dateSet.add(DateUtil.beginOfDay(dateFunc.apply(t)));
        }

        // 查询汇率信息（外币对 CNY）
        if (CollUtil.isNotEmpty(currencyNameSet) && CollUtil.isNotEmpty(dateSet)) {
            rateMap = getSysRateService().getRateMapByCurrencyAndDate(currencyNameSet.stream().toList(), dateSet.stream().toList());
        }
        // 非 CNY 本位时按业务日期查询本位币对 CNY 汇率（键格式: 币别-yyyy-MM-dd，SQL 含最近一次非空回退）
        Map<String, BigDecimal> baseRateMap = new HashMap<>();
        if (!cnyCurrency.equals(baseCurrency) && CollUtil.isNotEmpty(dateSet)) {
            Set<String> dateStrSet = dateSet.stream().map(DateUtil::formatDate).collect(Collectors.toSet());
            baseRateMap = getSysRateService().listBySubmitDateAndCurrency(dateStrSet, Collections.singleton(baseCurrency));
        }

        // 执行转换（本位币行恒等返回；CNY 行在非 CNY 本位下按第二跳汇率折算）
        for (T t : list) {
            if (StringUtils.isBlank(currencyFunc.apply(t))) {
                continue;
            }
            String rowCurrency = currencyFunc.apply(t);
            if (baseCurrency.equals(rowCurrency)) {
                consumerAmount.accept(t, amountFunc.apply(t));
                continue;
            }
            String dateKey = DateUtil.formatDate(DateUtil.beginOfDay(dateFunc.apply(t)));
            BigDecimal rate = cnyCurrency.equals(rowCurrency)
                    ? BigDecimal.ONE : rateMap.get(currencyNameDateFunc.apply(t));
            if (Objects.isNull(rate)) {
                log.error("币别转换数据转换异常 数据库中没有查到对应的币别对应的日期信息：{}", currencyNameDateFunc.apply(t));
                throw new ServiceException(BusinessCenterErrorCode.E39481);
            }
            BigDecimal cnyAmount = AmountUtil.multiplySevenPlaces(amountFunc.apply(t), rate);
            if (cnyCurrency.equals(baseCurrency)) {
                consumerAmount.accept(t, cnyAmount);
                continue;
            }
            BigDecimal baseRate = baseRateMap.get(baseCurrency + "-" + dateKey);
            if (Objects.isNull(baseRate)) {
                log.error("币别转换数据转换异常 数据库中没有查到本位币对应日期的汇率信息：{}-{}", baseCurrency, dateKey);
                throw new ServiceException(BusinessCenterErrorCode.E39481);
            }
            consumerAmount.accept(t, AmountUtil.divideSevenPlaces(cnyAmount, baseRate));
        }
    }
}
