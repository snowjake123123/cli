package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.system.entity.SysExchangeRate;
import com.huake.erp.model.system.vo.req.SysExchangeRatePageVo;
import com.huake.erp.model.system.vo.resp.SysExchangeRateRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2024-10-16
 */
@Mapper
public interface SysExchangeRateMapper extends BaseMapper<SysExchangeRate> {

    List<SysExchangeRate> getList(@Param("condition") SysExchangeRatePageVo reqVo);

    /**
     * 从全局原始牌价查询组织本位币展示汇率，不对公共牌价及查询 CTE 注入租户条件。
     *
     * @param reqVo        查询日期及关键词
     * @param baseCurrency 当前组织本位币英文简称
     * @return 排除本位币后的汇率列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysExchangeRateRespVo> getDisplayRateList(@Param("condition") SysExchangeRatePageVo reqVo,
                                                  @Param("baseCurrency") String baseCurrency);

    /**
     * 对全局牌价完成币种补行、换算和筛选后执行数据库分页。
     *
     * @param page         数据库分页参数
     * @param reqVo        查询日期及关键词
     * @param baseCurrency 当前组织本位币英文简称
     * @return 组织本位币汇率分页结果
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<SysExchangeRateRespVo> getDisplayRatePage(Page<SysExchangeRateRespVo> page,
                                                  @Param("condition") SysExchangeRatePageVo reqVo,
                                                  @Param("baseCurrency") String baseCurrency);

    List<SysExchangeRate> listBySubmitDateAndCurrency(@Param("submitDates") Set<String> submitDates,
                                                      @Param("currencyNames") Set<String> currencyNames);

    List<SysExchangeRate> selectRatesByCurrencyAndUpdateTime(@Param("submitDates") Set<String> submitDates,
                                                             @Param("currencies") Set<String> currencies);

    /**
     * 根据币别和日期查询汇率
     *
     * @param currencyNameList 币别名称列表
     * @param submitDateList   日期列表
     * @return 汇率列表
     */
    List<SysExchangeRate> getRateMapByCurrencyAndDate(@Param("currencyNameList") List<String> currencyNameList,
                                                      @Param("submitDateList") List<Date> submitDateList);

    /**
     * 根据币别获取最近日期汇率
     * @param currencyEnNameList
     * @return
     */
    List<SysExchangeRate> getCurrentRateWithCurrencyEnName(@Param("currencyNameList") List<String> currencyEnNameList);
}
