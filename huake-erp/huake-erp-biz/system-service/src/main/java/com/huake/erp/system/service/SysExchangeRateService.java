package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.resp.BizRealTimeExchangeRateResp;
import com.huake.erp.business.vo.resp.CnInvestingHistoryExchangeRateResp;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysExchangeRate;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.model.system.vo.req.SysExchangeRatePageVo;
import com.huake.erp.model.system.vo.resp.SysExchangeRateRespVo;
import com.huake.erp.system.dao.SysExchangeRateMapper;
import com.huake.erp.system.util.ChinaMoneyRealTimeRateParser;
import com.huake.erp.system.util.CnInvestingHistoryRateParser;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2024-10-16
 */
@Slf4j
@Service
public class SysExchangeRateService extends ServiceImpl<SysExchangeRateMapper, SysExchangeRate> {

    /**
     * GGXM-2285 C-01：交叉汇率当日无牌价时向前回退的自然日窗口大小。
     */
    private static final int RATE_FALLBACK_DAYS = 7;
    @Resource
    private SysExchangeRateMapper exchangeRateMapper;

    public BaseResult<Boolean> syncRealTimeRate() {
        doSyncRealTimeRate();
        return BaseResult.ofSuccess();
    }

    private void doSyncRealTimeRate() {
        String key = CharSequenceUtil.format(CommonCachePrefix.RATE_SYNC_LOCK);
        String lockValue = String.valueOf(System.currentTimeMillis());
        try {
            if (Boolean.FALSE.equals(RedisUtil.strSetIfAbsent(key, lockValue, 100L))) {
                log.warn("Sync RealTime rate locked. execute time: {}", new Date());
                return;
            }

            // 获取实时数据
            BizRealTimeExchangeRateResp parse = ChinaMoneyRealTimeRateParser.parse();
            if (Objects.isNull(parse)) {
                log.error("Sync RealTime rate error. execute time: {}", new Date());
                return;
            }
            String showDate = parse.getData().getShowDateCN();
            DateTime dateTime = DateUtil.parseDateTime(showDate);
            List<BizRealTimeExchangeRateResp.Record> realTimeRecord = parse.getRecords();
            List<BizRealTimeExchangeRateResp.Record> supportRecord = realTimeRecord.stream()
                    .filter(item -> SupportCurrencyEnum.checkValueWithEn(item.getCcyPair())).toList();
            if (CollUtil.isEmpty(supportRecord)) {
                log.error("Sync RealTime rate error. execute time: {}", new Date());
            }
            // 查询全部
            String today = DateUtil.today();
            List<SysExchangeRate> todayExchangeRates = exchangeRateMapper.getList(new SysExchangeRatePageVo(today));
            if (CollUtil.isEmpty(todayExchangeRates)) {
                List<SysExchangeRate> yesterdayRates = exchangeRateMapper.getList(new SysExchangeRatePageVo(DateUtil.formatDate(DateUtil.yesterday())));

                if (CollUtil.isNotEmpty(supportRecord)) {
                    firstInsertTodayRate(supportRecord, dateTime, yesterdayRates);
                } else {
                    //获取昨天的数据填充至今天
                    Date date = new Date();
                    for (SysExchangeRate yesterdayRate : yesterdayRates) {
                        yesterdayRate.setUpdateTime(date);
                        yesterdayRate.setId(IdWorker.getId());
                    }
                    saveBatch(yesterdayRates);
                }
            } else {
                DateTime now = new DateTime();
                if (CollUtil.isNotEmpty(supportRecord)) {
                    List<SysExchangeRate> toUpdateList = new ArrayList<>();
                    for (SysExchangeRate exchangeRate : todayExchangeRates) {
                        Optional<BizRealTimeExchangeRateResp.Record> first = supportRecord.stream()
                                .filter(item -> ObjectUtil.equals(item.getCcyPair(), exchangeRate.getCurrencyNameEn())).findFirst();
                        if (first.isPresent() && ObjectUtil.isNotNull(first.get().getBidPrc())) {
                            String bidPrcStr = first.get().getBidPrc();
                            if (CharSequenceUtil.isNotBlank(bidPrcStr) && !"---".equals(bidPrcStr.trim())) {
                                try {
                                    exchangeRate.setCloseRate(first.get().getBidPrc());
                                    exchangeRate.setRtUpdateDate(dateTime);
                                    exchangeRate.setUpdateTime(now);
                                    toUpdateList.add(exchangeRate);
                                } catch (NumberFormatException e) {
                                    log.warn("Invalid bid price format for currency: {}, value: {}", exchangeRate.getCurrencyNameEn(), bidPrcStr);
                                }
                            }
                        }
                    }
                    if (!toUpdateList.isEmpty()) {
                        super.updateBatchById(toUpdateList);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error while syncing real time rate.", e);
        } finally {
            String currentValue = RedisUtil.strGet(key);
            if (lockValue.equals(currentValue)) {
                RedisUtil.strDelByKey(key);
            }
        }
    }

    private void firstInsertTodayRate(List<BizRealTimeExchangeRateResp.Record> realTimeRecord, DateTime dateTime, List<SysExchangeRate> yesterdayRates) {
        Map<String, SysExchangeRate> oldRates = yesterdayRates.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getCloseRate()))
                .collect(Collectors.toMap(SysExchangeRate::getCurrencyNameEn, rate -> rate));

        DateTime now = new DateTime();
        List<SysExchangeRate> list = new ArrayList<>();

        for (BizRealTimeExchangeRateResp.Record record : realTimeRecord) {
            SysExchangeRate exchangeRate = new SysExchangeRate();
            String ccyPair = record.getCcyPair();
            try {
                SupportCurrencyEnum currencyEnum = SupportCurrencyEnum.parseValueByEnName(ccyPair);
                if (ObjectUtil.isNull(currencyEnum)) {
                    exchangeRate.setCurrencyId(-1L);
                } else {
                    exchangeRate.setCurrencyId(Long.valueOf(currencyEnum.getCurrencyId()));
                    exchangeRate.setCurrencyNameCn(currencyEnum.getCurrencyNameCn());
                    exchangeRate.setOrderNum(currencyEnum.getCurrencyId());
                }
            } catch (Exception e) {
                exchangeRate.setCurrencyId(-1L);
                log.error("Error parsing currency enum for {}: {}", ccyPair, e.getMessage());
                exchangeRate.setCurrencyNameCn(ccyPair);
            }
            exchangeRate.setCurrencyNameEn(ccyPair);
            exchangeRate.setCloseRate(record.getBidPrc());
            exchangeRate.setRtUpdateDate(dateTime);
            if (oldRates.containsKey(ccyPair)) {
                exchangeRate.setCloseRate(oldRates.get(ccyPair).getCloseRate());
                exchangeRate.setRtUpdateDate(oldRates.get(ccyPair).getRtUpdateDate());
                exchangeRate.setPreCloseRate(oldRates.get(ccyPair).getCloseRate());
            }
            exchangeRate.setUpdateTime(now);
            String closeRate = exchangeRate.getCloseRate();
            if (CharSequenceUtil.isBlank(closeRate) || "---".equals(closeRate.trim())) {
                exchangeRate.setCloseRate(null);
            }
            list.add(exchangeRate);
        }
        super.saveBatch(list);
    }

    /**
     * 查询各币别兑组织本位币的展示汇率，不改变内部原始牌价查询口径。
     *
     * @param reqVo        查询日期及关键词
     * @param baseCurrency 当前组织本位币英文简称
     * @return 排除本位币后的展示汇率列表，缺失牌价返回空汇率
     */
    public List<SysExchangeRateRespVo> getDisplayRateList(SysExchangeRatePageVo reqVo, String baseCurrency) {
        if (CharSequenceUtil.isBlank(reqVo.getDate())) {
            reqVo.setDate(DateUtil.today());
        }
        log.debug("查询本位币汇率列表，date:{}，baseCurrency:{}", reqVo.getDate(), baseCurrency);
        return exchangeRateMapper.getDisplayRateList(reqVo, baseCurrency);
    }

    /**
     * 按查询日期计算展示汇率，币种补行、过滤及总数统计均在数据库分页前完成。
     *
     * @param reqVo        日期、关键词及分页条件
     * @param baseCurrency 当前组织本位币英文简称
     * @return 组织本位币汇率分页结果
     */
    public Page<SysExchangeRateRespVo> getDisplayRatePage(SysExchangeRatePageVo reqVo, String baseCurrency) {
        if (CharSequenceUtil.isBlank(reqVo.getDate())) {
            reqVo.setDate(DateUtil.today());
        }
        log.debug("查询本位币汇率分页，date:{}，baseCurrency:{}", reqVo.getDate(), baseCurrency);
        Page<SysExchangeRateRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        // 包含窗口去重和虚拟 CNY 行，按完整展示查询统计总数，避免优化移除必要的查询结构。
        page.setOptimizeCountSql(false);
        return exchangeRateMapper.getDisplayRatePage(page, reqVo, baseCurrency);
    }

    public List<SysExchangeRate> getRateList(SysExchangeRatePageVo reqVo) {
        String date = reqVo.getDate();
        if (Objects.isNull(date)) {
            date = DateUtil.today();
            reqVo.setDate(date);
        }
        List<SysExchangeRate> rates = exchangeRateMapper.getList(reqVo);
//        if (CollUtil.isEmpty(rates) && DateUtil.today().equals(reqVo.getDate())) {
//            syncRealTimeRate();
//            rates = exchangeRateMapper.getList(reqVo);
//        }
        return rates;
    }

    public BaseResult<SysExchangeRate> getRateByCurrencyId(Long currencyId, Boolean isRealTime) {
        if (Boolean.TRUE.equals(isRealTime)) {
            syncRealTimeRate();
        }
        return BaseResult.ofSuccess(getRateByCurrencyId(currencyId));
    }

    public SysExchangeRate getRateByCurrencyId(Long currencyId) {
        List<SysExchangeRate> exchangeRates = getRateList(new SysExchangeRatePageVo());
        Map<Long, SysExchangeRate> exchangeRateMap =
                exchangeRates.stream().collect(Collectors.toMap(SysExchangeRate::getCurrencyId, p -> p));
        return exchangeRateMap.get(currencyId);
    }

    public BaseResult<Boolean> historySyncRate() {
        CnInvestingHistoryExchangeRateResp parse = CnInvestingHistoryRateParser.parse();
        if (Objects.isNull(parse)) {
            return BaseResult.ofFail(CommonErrorCode.NO_DATA_RETRIEVED);
        }

        List<CnInvestingHistoryExchangeRateResp.DataItem> records = parse.getData();
        Map<String, String> historyCloseRateMap = records.stream()
                .collect(Collectors.toMap(CnInvestingHistoryExchangeRateResp.DataItem::getRowDateTimestamp, CnInvestingHistoryExchangeRateResp.DataItem::getLastClose));
        List<SysExchangeRate> list = new ArrayList<>();
        List<CnInvestingHistoryExchangeRateResp.DataItem> sortList = records.stream()
                .sorted(Comparator.comparing(CnInvestingHistoryExchangeRateResp.DataItem::getRowDateTimestamp)).toList();

        List<String> unCheakedList = new ArrayList<>();
        for (CnInvestingHistoryExchangeRateResp.DataItem record : sortList) {
            addUnCheakRates(unCheakedList, historyCloseRateMap, list);

            unCheakedList.clear();
            SysExchangeRate exchangeRate = new SysExchangeRate();
            replaceCurrencyInfo(exchangeRate);

            String lastClose = record.getLastClose();
            exchangeRate.setCloseRate(lastClose);

            String rowDateTimestamp = record.getRowDateTimestamp();
            DateTime dateTime2 = DateUtil.parseUTC(rowDateTimestamp);
            dateTime2.offset(DateField.HOUR, -24);
            String preLastClose = historyCloseRateMap.get(DateUtil.format(dateTime2, "yyyy-MM-dd'T'HH:mm:ss'Z'"));
            exchangeRate.setPreCloseRate(preLastClose);
            exchangeRate.setRtUpdateDate(DateUtil.parseUTC(rowDateTimestamp));
            list.add(exchangeRate);

            addTomorrow(record.getRowDateTimestamp(), unCheakedList);
        }
        saveBatch(list);

        return BaseResult.ofSuccess();
    }

    private static void addUnCheakRates(List<String> unCheakedList,
                                        Map<String, String> historyCloseRateMap, List<SysExchangeRate> list) {
        if (CollUtil.isNotEmpty(unCheakedList) && !historyCloseRateMap.containsKey(unCheakedList.get(0))) {
            String sortTimeList = unCheakedList.get(0);

            SysExchangeRate exchangeRate = new SysExchangeRate();

            //每次替换
            replaceCurrencyInfo(exchangeRate);

            //获取昨天的收盘价，做为今天的收盘价及前一天的收盘价
            DateTime dateTime2 = DateUtil.parseUTC(sortTimeList);
            dateTime2.offset(DateField.HOUR, -24);
            String preLastClose = historyCloseRateMap.get(DateUtil.format(dateTime2, "yyyy-MM-dd'T'HH:mm:ss'Z'"));
            exchangeRate.setCloseRate(preLastClose);
            exchangeRate.setPreCloseRate(preLastClose);
            historyCloseRateMap.put(sortTimeList, preLastClose);

            exchangeRate.setRtUpdateDate(DateUtil.parseUTC(sortTimeList));
            list.add(exchangeRate);

            unCheakedList.clear();
            addTomorrow(sortTimeList, unCheakedList);
            addUnCheakRates(unCheakedList, historyCloseRateMap, list);
        }
    }

    private static void replaceCurrencyInfo(SysExchangeRate exchangeRate) {
        SupportCurrencyEnum countryCurrencyEnum = SupportCurrencyEnum.parseValueByEnName("THB");
        exchangeRate.setCurrencyId(countryCurrencyEnum.getCurrencyId().longValue());
        exchangeRate.setCurrencyNameCn(countryCurrencyEnum.getCurrencyNameCn());
        exchangeRate.setCurrencyNameEn(countryCurrencyEnum.getCurrencyNameEn());
        exchangeRate.setOrderNum(countryCurrencyEnum.getCurrencyId());

    }

    private static void addTomorrow(String rowDateTimestamp, List<String> unCheakedList) {
        DateTime nextDateTime = DateUtil.parseUTC(rowDateTimestamp);
        nextDateTime.offset(DateField.HOUR, 24);
        String format = DateUtil.format(nextDateTime, "yyyy-MM-dd'T'HH:mm:ss'Z'");
        unCheakedList.add(format);
    }

    public Map<String, BigDecimal> getRateMap(Boolean isSync) {
        if (Boolean.TRUE.equals(isSync)) {
            this.syncRealTimeRate();
        }
        List<SysExchangeRate> exchangeRates = this.getRateList(new SysExchangeRatePageVo())
                .stream().filter(rate -> !Objects.isNull(rate.getCloseRate())).collect(Collectors.toList());
        return CollUtil.toMap(exchangeRates, new HashMap<>(), SysExchangeRate::getCurrencyNameEn, v -> new BigDecimal(v.getCloseRate()));
    }

    public Map<String, BigDecimal> getRateMap() {
        return getRateMap(false);
    }

    /**
     * 按提交日期集合与币别集合查询历史收盘牌价。
     *
     * @param submitDates  日期串集合（yyyy-MM-dd）
     * @param currencyNames 币别英文简称集合
     * @return 汇率表（key：币别-日期，value：对 CNY 收盘价）
     */
    public Map<String, BigDecimal> listBySubmitDateAndCurrency(Set<String> submitDates, Set<String> currencyNames) {
        Map<String, BigDecimal> rateMap = new HashMap<>();
        if (CollUtil.isEmpty(submitDates) || CollUtil.isEmpty(currencyNames)) {
            return rateMap;
        }
        List<SysExchangeRate> exchangeRates = baseMapper.listBySubmitDateAndCurrency(submitDates, currencyNames);
        exchangeRates.forEach(i -> {
            // 使用线程安全的格式化，避免并发请求导致汇率键串日。
            String formatDate = DateUtil.formatDate(i.getUpdateTime());
            String key = i.getCurrencyNameEn() + "-" + formatDate;
            if (Objects.nonNull(i.getCloseRate())) {
                rateMap.put(key, new BigDecimal(i.getCloseRate()));
            } else {
                log.error("Currency rate is null: {}, {}", i.getCurrencyNameEn(), formatDate);
            }
        });
        return rateMap;
    }


    /**
     * 按日期与币别查询原始牌价记录（含收盘价为空的行，供调用方自行判定缺失）。
     *
     * @param submitDates 日期串集合（yyyy-MM-dd）
     * @param currencies  币别英文简称集合
     * @return 牌价记录列表
     */
    public List<SysExchangeRate> selectRatesByCurrencyAndUpdateTime(Set<String> submitDates, Set<String> currencies) {
        return baseMapper.selectRatesByCurrencyAndUpdateTime(submitDates, currencies);
    }

    /**
     * 获取指定业务日期下两币别间的交叉汇率（两跳法：from→CNY ÷ to→CNY）。
     *
     * <p>口径与回退规则同 {@link #getCrossRateDetail(String, String, Date)}。</p>
     *
     * @param fromCurrency 源币别英文简称
     * @param toCurrency   目标币别英文简称
     * @param bizDate      业务日期
     * @return from→to 交叉汇率（7 位小数 HALF_UP）
     */
    public BigDecimal getCrossRate(String fromCurrency, String toCurrency, Date bizDate) {
        return getCrossRateDetail(fromCurrency, toCurrency, bizDate).getCrossRate();
    }

    /**
     * 获取指定业务日期下两币别间的交叉汇率明细（两跳法：from→CNY ÷ to→CNY，
     * 两跳各自牌价一并返回，供切换重算审计留痕 rate_used）。
     *
     * <p>GGXM-2285 C-01 口径：当日无牌价时向前回退最近 7 个自然日取最新可用汇率
     * （周末/节假日汇率源不更新牌价）。汇率表以币别对 CNY 收盘价为基准，CNY 自身
     * 无牌价行，视作 1。找不到任何可用汇率时抛出 16770。</p>
     *
     * @param fromCurrency 源币别英文简称
     * @param toCurrency   目标币别英文简称
     * @param bizDate      业务日期
     * @return 两跳牌价与合并交叉汇率
     */
    public CrossRateDetail getCrossRateDetail(String fromCurrency, String toCurrency, Date bizDate) {
        log.info("查询交叉汇率，from:{}，to:{}，bizDate:{}", fromCurrency, toCurrency, bizDate);
        if (CharSequenceUtil.equalsIgnoreCase(fromCurrency, toCurrency)) {
            return new CrossRateDetail(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
        }
        // LinkedHashSet 保持从业务日期当日向前逐日回退的顺序
        Set<String> orderedDates = new LinkedHashSet<>(RATE_FALLBACK_DAYS);
        DateTime cursor = DateUtil.beginOfDay(bizDate);
        for (int i = 0; i < RATE_FALLBACK_DAYS; i++) {
            orderedDates.add(DateUtil.formatDate(cursor));
            cursor = DateUtil.offsetDay(cursor, -1);
        }
        Set<String> currencyNames = new HashSet<>(2);
        currencyNames.add(fromCurrency.toUpperCase());
        currencyNames.add(toCurrency.toUpperCase());
        currencyNames.remove("CNY");
        Map<String, BigDecimal> rateMap = listBySubmitDateAndCurrency(orderedDates, currencyNames);
        BigDecimal fromRate = resolveRateWithFallback(rateMap, fromCurrency, orderedDates);
        BigDecimal toRate = resolveRateWithFallback(rateMap, toCurrency, orderedDates);
        // 例：USD→CNY 7.2、HKD→CNY 0.9，则 USD→HKD = 7.2 ÷ 0.9 = 8.0
        return new CrossRateDetail(fromRate, toRate, fromRate.divide(toRate, 7, RoundingMode.HALF_UP));
    }

    /**
     * 批量获取业务日期的源币兑指定本位币汇率，复用单笔查询的七日回退与有效牌价校验。
     *
     * @param rateDatesByCurrency 源币及其实际需要换算的业务日期
     * @param baseCurrency 本次请求固定的组织本位币
     * @return 源币-yyyy-MM-dd 到两跳原始牌价及七位交叉汇率的映射
     * @throws ServiceException 所需历史牌价不可用
     */
    public Map<String, CrossRateDetail> getCrossRates(Map<String, Set<Date>> rateDatesByCurrency, String baseCurrency) {
        return loadCrossRates(rateDatesByCurrency, baseCurrency, true);
    }

    /**
     * 批量取得报表可用的历史交叉汇率，缺失项由报表按历史金额口径回退。
     *
     * @param rateDatesByCurrency 源币及需要换算的业务日期
     * @param baseCurrency 当前组织本位币
     * @return 可用的币别日期汇率映射，缺少牌价的项不返回
     */
    public Map<String, CrossRateDetail> findCrossRates(Map<String, Set<Date>> rateDatesByCurrency, String baseCurrency) {
        return loadCrossRates(rateDatesByCurrency, baseCurrency, false);
    }

    /**
     * 共用历史牌价批量查询，报表允许缺少牌价，记账与本位币切换仍要求完整牌价。
     */
    private Map<String, CrossRateDetail> loadCrossRates(Map<String, Set<Date>> rateDatesByCurrency,
                                                       String baseCurrency, boolean required) {
        Map<String, Set<String>> candidates = new HashMap<>();
        Set<String> queryDates = new HashSet<>();
        Set<String> currencies = new HashSet<>();
        rateDatesByCurrency.forEach((currency, dates) -> {
            if (currency.equalsIgnoreCase(baseCurrency)) {
                return;
            }
            currencies.add(currency.toUpperCase(Locale.ROOT));
            for (Date date : dates) {
                String dateKey = DateUtil.formatDate(date);
                Set<String> orderedDates = new LinkedHashSet<>(RATE_FALLBACK_DAYS);
                for (int i = 0; i < RATE_FALLBACK_DAYS; i++) {
                    orderedDates.add(DateUtil.formatDate(DateUtil.offsetDay(date, -i)));
                }
                candidates.put(dateKey, orderedDates);
                queryDates.addAll(orderedDates);
            }
        });
        currencies.add(baseCurrency.toUpperCase(Locale.ROOT));
        currencies.remove("CNY");
        Map<String, BigDecimal> rates;
        try {
            rates = listBySubmitDateAndCurrency(queryDates, currencies);
        } catch (NumberFormatException e) {
            log.warn("历史牌价格式无效，baseCurrency = {}", baseCurrency, e);
            if (required) {
                throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_RATE_NOT_FOUND);
            }
            return new HashMap<>();
        }
        Map<String, CrossRateDetail> result = new HashMap<>();
        rateDatesByCurrency.forEach((currency, dates) -> {
            for (Date date : dates) {
                String dateKey = DateUtil.formatDate(date);
                CrossRateDetail detail = new CrossRateDetail(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
                if (!currency.equalsIgnoreCase(baseCurrency)) {
                    Set<String> orderedDates = candidates.get(dateKey);
                    BigDecimal fromRate = required ? resolveRateWithFallback(rates, currency, orderedDates)
                            : findRateWithFallback(rates, currency, orderedDates);
                    BigDecimal toRate = required ? resolveRateWithFallback(rates, baseCurrency, orderedDates)
                            : findRateWithFallback(rates, baseCurrency, orderedDates);
                    if (fromRate == null || toRate == null) {
                        log.warn("报表历史牌价缺失，currency = {}，baseCurrency = {}，date = {}",
                                currency, baseCurrency, dateKey);
                        continue;
                    }
                    detail = new CrossRateDetail(fromRate, toRate, fromRate.divide(toRate, 7, RoundingMode.HALF_UP));
                }
                result.put(currency + "-" + dateKey, detail);
            }
        });
        return result;
    }

    /**
     * 批量查询各业务日期的币别对CNY牌价，沿用交叉汇率的历史回退规则。
     *
     * @param currency 币别英文简称
     * @param rateDates 原换算日期集合
     * @return 日期yyyy-MM-dd与实际采用牌价的映射；无牌价时为null，由实际换算校验以兼容零金额及同币种
     */
    public Map<String, BigDecimal> getToCnyRates(String currency, Set<Date> rateDates) {
        Map<String, Set<String>> candidates = new HashMap<>();
        Set<String> queryDates = new HashSet<>();
        for (Date rateDate : rateDates) {
            Set<String> orderedDates = new LinkedHashSet<>(RATE_FALLBACK_DAYS);
            for (int i = 0; i < RATE_FALLBACK_DAYS; i++) {
                orderedDates.add(DateUtil.formatDate(DateUtil.offsetDay(rateDate, -i)));
            }
            candidates.put(DateUtil.formatDate(rateDate), orderedDates);
            queryDates.addAll(orderedDates);
        }
        Map<String, BigDecimal> rates = "CNY".equalsIgnoreCase(currency) ? new HashMap<>()
                : listBySubmitDateAndCurrency(queryDates, Set.of(currency));
        Map<String, BigDecimal> result = new HashMap<>();
        // 预取允许缺牌价；零金额和同币种无需第二跳，真正换算时再阻断缺牌价。
        candidates.forEach((date, orderedDates) -> result.put(date, "CNY".equalsIgnoreCase(currency) ? BigDecimal.ONE
                : orderedDates.stream().map(candidate -> rates.get(currency.toUpperCase() + "-" + candidate))
                        .filter(rate -> rate != null && rate.signum() > 0).findFirst().orElse(null)));
        return result;
    }

    /**
     * 交叉汇率明细（两跳各自对 CNY 牌价 + 合并交叉汇率）。
     */
    @Getter
    @RequiredArgsConstructor
    public static class CrossRateDetail {

        /** 源币别（旧本位）对 CNY 牌价（业务日期口径，含 7 日回退） */
        private final BigDecimal fromToCny;

        /** 目标币别（新本位）对 CNY 牌价（业务日期口径，含 7 日回退） */
        private final BigDecimal toToCny;

        /** from→to 合并交叉汇率（fromToCny ÷ toToCny，7 位 HALF_UP） */
        private final BigDecimal crossRate;
    }

    /**
     * 按日期从近到远在汇率结果中解析币别对 CNY 的牌价，全部缺失时抛出 16770。
     *
     * @param rateMap      汇率结果（key：币别-日期）
     * @param currencyName 币别英文简称
     * @param orderedDates 从近到远排列的候选日期
     * @return 币别对 CNY 汇率
     */
    private BigDecimal resolveRateWithFallback(Map<String, BigDecimal> rateMap, String currencyName,
                                               Set<String> orderedDates) {
        BigDecimal rate = findRateWithFallback(rateMap, currencyName, orderedDates);
        if (rate != null) {
            return rate;
        }
        log.error("交叉汇率解析失败，币别[{}]在近 7 个自然日内无可用牌价", currencyName);
        throw new ServiceException(AdminErrorCode.ORG_BASE_CURRENCY_SWITCH_RATE_NOT_FOUND);
    }

    /**
     * 沿用七日牌价回退范围，供查询报表识别缺失牌价。
     */
    private BigDecimal findRateWithFallback(Map<String, BigDecimal> rateMap, String currencyName,
                                            Set<String> orderedDates) {
        if ("CNY".equalsIgnoreCase(currencyName)) {
            return BigDecimal.ONE;
        }
        for (String dateStr : orderedDates) {
            BigDecimal rate = rateMap.get(currencyName.toUpperCase() + "-" + dateStr);
            if (rate != null && rate.signum() > 0) {
                return rate;
            }
        }
        return null;
    }

    /**
     * 根据币别和日期获取汇率
     *
     * @param currencyNameList 币别列表
     * @param submitDateList   日期列表
     * @return 汇率 key : 币别 + 日期 value : 汇率
     */
    public Map<String, BigDecimal> getRateMapByCurrencyAndDate(List<String> currencyNameList, List<Date> submitDateList) {
        List<SysExchangeRate> list = exchangeRateMapper.getRateMapByCurrencyAndDate(currencyNameList, submitDateList);
        List<SysExchangeRate> closeRateNullList = list.stream().filter(v -> v.getCloseRate() == null).collect(Collectors.toList());
        if (CollUtil.isNotEmpty(closeRateNullList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39481);
        }
        return list.stream().collect(Collectors.toMap(SysExchangeRate::getCloseCurrencyNameRate,
                v -> new BigDecimal(v.getCloseRate()), (v1, v2) -> v1));
    }

    public Map<String, BigDecimal> getCurrentRateWithCurrencyEnName(List<String> currencyEnNameList) {
        List<SysExchangeRate> list = exchangeRateMapper.getCurrentRateWithCurrencyEnName(currencyEnNameList);
        return list.stream()
                .filter(rate -> rate.getCurrencyNameEn() != null && rate.getCloseRate() != null)
                .collect(Collectors.toMap(
                        SysExchangeRate::getCurrencyNameEn,
                        rate -> new BigDecimal(rate.getCloseRate()),
                        (oldValue, newValue) -> oldValue
                ));
    }
}
