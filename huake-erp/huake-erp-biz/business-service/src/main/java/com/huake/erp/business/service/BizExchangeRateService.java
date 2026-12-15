package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizExchangeRateMapper;
import com.huake.erp.business.entity.BizExchangeRate;
import com.huake.erp.business.enums.CountryCurrencyEnum;
import com.huake.erp.business.util.rate.BocCurrencyParser;
import com.huake.erp.business.vo.req.BizExchangeRateReqVo;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.model.base.constants.CommonCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * (BizExchangeRate)表服务实现类
 *
 * @author sunxk
 * @since 2023-03-14
 */
@Slf4j
@Service
public class BizExchangeRateService extends ServiceImpl<BizExchangeRateMapper, BizExchangeRate> {

    @Resource
    private BizExchangeRateMapper exchangeRateMapper;


    /**
     * 查询汇率列表
     *
     * @return #{@link BizExchangeRate}
     */
    public Page<BizExchangeRate> getPage(BizExchangeRateReqVo reqVo) {
        List<BizExchangeRate> rateList = this.getRateList(reqVo);
        return PageUtil.getPage(rateList, reqVo.getPageNum(), reqVo.getPageSize());
    }


    /**
     * 查询汇率列表
     *
     * @return #{@link BizExchangeRate}
     */
    public List<BizExchangeRate> getRateList(BizExchangeRateReqVo reqVo) {
        String date = reqVo.getDate();
        if (Objects.isNull(date)) {
            date = DateUtil.today();
            reqVo.setDate(date);
        }
        String key = CharSequenceUtil.format(CommonCachePrefix.EXCHANGE_RATE, date);
        List<BizExchangeRate> rates = RedisUtil.strGet(key);
        if (CollUtil.isNotEmpty(rates)) {
            // 过滤搜索条件
            String keyword = reqVo.getKeyword();
            if (CharSequenceUtil.isNotEmpty(keyword)) {
                rates = rates.stream().filter(rate -> rate.getCurrencyNameCn().contains(keyword)
                        || rate.getCurrencyNameEn().contains(keyword)).toList();
            }
            return rates;
        }
        rates = exchangeRateMapper.getList(reqVo);
        if (CollUtil.isEmpty(rates)) {
            syncRate();
            rates = exchangeRateMapper.getList(reqVo);
        }
        if (CollUtil.isEmpty(rates)) {
            return rates;
        }
        RedisUtil.strSet(key, rates);
        return rates;
    }


    /**
     * 汇率同步
     *
     * @return true
     */
    public BaseResult<Boolean> syncRate() {
        exchangeRateSync();
        return BaseResult.ofSuccess(true);
    }

    /**
     * 汇率同步
     */
    private void exchangeRateSync() {
        // 查询全部
        String today = DateUtil.today();
        List<BizExchangeRate> exchangeRates = exchangeRateMapper.getList(new BizExchangeRateReqVo(today));
        List<Long> ids = exchangeRates.stream().map(BizExchangeRate::getId).toList();
        if (CollUtil.isNotEmpty(ids)) {
            exchangeRateMapper.deleteByIds(ids);
            String key = CharSequenceUtil.format(CommonCachePrefix.EXCHANGE_RATE, today);
            RedisUtil.delete(key);
        }
        // 优先解析中国银行数据
        List<BizExchangeRate> bizExchangeRates = BocCurrencyParser.parse();
        Map<String, List<BizExchangeRate>> cnNameMap = bizExchangeRates.stream().collect(Collectors.groupingBy(BizExchangeRate::getCurrencyNameEn));
        // 如果没有同步到汇率或者存在重复币别汇率 需要从中国外汇交易中心重新获取汇率
        if (CollUtil.isEmpty(bizExchangeRates) || CollUtil.size(cnNameMap) != CollUtil.size(bizExchangeRates)) {
            // 失败后获取昨天汇率
            bizExchangeRates = exchangeRateMapper.getList(new BizExchangeRateReqVo(DateUtil.formatDate(DateUtil.yesterday())));
            Date date = new Date();
            for (BizExchangeRate exchangeRate : bizExchangeRates) {
                exchangeRate.setUpdateDate(date);
                exchangeRate.setId(IdWorker.getId());
            }
            super.saveBatch(bizExchangeRates);
            return;
        }
        saveRate(bizExchangeRates);
    }


    private void saveRate(List<BizExchangeRate> exchangeRateList) {
        if (CollUtil.size(exchangeRateList) > 0) {
            BizExchangeRate exchangeRate = new BizExchangeRate();
            exchangeRate.setId(IdWorker.getId());
            exchangeRate.setExchangeRate(String.valueOf(BigDecimal.ONE));
            exchangeRate.setCurrencyId(Long.valueOf(CountryCurrencyEnum.CNY.getCurrencyId()));
            exchangeRate.setCurrencyNameCn(CountryCurrencyEnum.CNY.getCurrencyNameCn());
            exchangeRate.setCurrencyNameEn(CountryCurrencyEnum.CNY.getCurrencyNameEn());
            exchangeRate.setOrderNum(0);
            BizExchangeRate bizExchangeRate = exchangeRateList.get(0);
            exchangeRate.setUpdateDate(bizExchangeRate.getUpdateDate());
            exchangeRateList.add(exchangeRate);
            sort(exchangeRateList);
            super.saveBatch(exchangeRateList);
        }
    }

    private void sort(List<BizExchangeRate> exchangeRateList) {
        int i = NumberConstants.FIVE;
        for (BizExchangeRate rate : exchangeRateList) {
            if (CountryCurrencyEnum.USD.getCurrencyId().equals(rate.getCurrencyId().intValue())) {
                rate.setOrderNum(1);
                continue;
            } else if (CountryCurrencyEnum.EUR.getCurrencyId().equals(rate.getCurrencyId().intValue())) {
                rate.setOrderNum(2);
                continue;
            } else if (CountryCurrencyEnum.HKD.getCurrencyId().equals(rate.getCurrencyId().intValue())) {
                rate.setOrderNum(NumberConstants.THREE);
                continue;
            } else if (CountryCurrencyEnum.GBP.getCurrencyId().equals(rate.getCurrencyId().intValue())) {
                rate.setOrderNum(NumberConstants.FOUR);
                continue;
            } else {
                rate.setOrderNum(i);
            }
            i++;
        }
    }


    /**
     * 查询币种当日汇率（8点）
     *
     * @return 查询结果
     */
    public BaseResult<BizExchangeRate> getRateByCurrencyId(Long currencyId, boolean isRealTime) {
        if (isRealTime) {
            syncRate();
        }
        return BaseResult.ofSuccess(getRateByCurrencyId(currencyId));
    }


    /**
     * 查询币别汇率
     *
     * @param currencyId 币别id
     * @return #{@link BizExchangeRate}
     */
    public BizExchangeRate getRateByCurrencyId(Long currencyId) {
        List<BizExchangeRate> exchangeRates = getRateList(new BizExchangeRateReqVo());
        Map<Long, BizExchangeRate> exchangeRateMap =
                exchangeRates.stream().collect(Collectors.toMap(BizExchangeRate::getCurrencyId, p -> p));
        return exchangeRateMap.get(currencyId);
    }


    /**
     * 查询汇率map
     *
     * @param isSync 是否需要同步最新汇率
     * @return map
     */
    public Map<String, BigDecimal> getRateMap(Boolean isSync) {
        if (Boolean.TRUE.equals(isSync)) {
            this.syncRate();
        }
        List<BizExchangeRate> exchangeRates = this.getRateList(new BizExchangeRateReqVo());
        return CollUtil.toMap(exchangeRates, new HashMap<>(), BizExchangeRate::getCurrencyNameEn, v -> new BigDecimal(v.getExchangeRate()));
    }


    /**
     * 查询汇率map
     *
     * @return map
     */
    public Map<String, BigDecimal> getRateMap() {
        return getRateMap(false);
    }


}

