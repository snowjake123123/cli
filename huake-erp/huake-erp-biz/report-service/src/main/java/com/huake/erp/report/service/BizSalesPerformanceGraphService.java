package com.huake.erp.report.service;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import com.huake.erp.business.vo.req.BizSalesPerformanceGraphReqVo;
import com.huake.erp.business.vo.resp.BizCrmAssetVal;
import com.huake.erp.business.vo.resp.BizReceivedPerformance;
import com.huake.erp.business.vo.resp.BizSalesPerformanceGraphRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.report.dao.BizSalesPerformanceGraphMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 销售业绩曲线图业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-27
 */
@Service
public class BizSalesPerformanceGraphService {

    @Resource
    private BizSalesPerformanceGraphMapper performanceGraphMapper;

    /**
     * 获取销售业绩曲线图数据结果集
     *
     * @param reqVo 请求参数
     * @return 数据结果集
     */
    public BaseResult<BizSalesPerformanceGraphRespVo> getGraphData(BizSalesPerformanceGraphReqVo reqVo) {
        BizSalesPerformanceGraphRespVo respVo = new BizSalesPerformanceGraphRespVo();
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!user.isOrgGeneralManager()) {
            reqVo.setUserId(user.getUserId());
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setTimeParam(reqVo.getPrimaryYear());
        if (CharSequenceUtil.isBlank(reqVo.getPrimaryYear())) {
            LocalDate now = LocalDate.now();
            reqVo.setTimeParam(now.getYear() + "");
        }
        // 主年份客户资产
        List<BizCrmAssetVal> primaryCrmAssetVal = performanceGraphMapper.getCrmAssetVal(reqVo);
        primaryCrmAssetVal.forEach(i -> i.setTotalTransaction(i.getTotalTransaction()
                .divide(new BigDecimal("10000"), RoundingMode.HALF_UP)));
        // 主年份到账业绩金额
        List<BizReceivedPerformance> primaryReceivedPerformances =
                performanceGraphMapper.getReceivedPerformances(reqVo);
        primaryReceivedPerformances.forEach(i -> i.setReceivedAmount(i.getReceivedAmount()
                .divide(new BigDecimal("10000"), RoundingMode.HALF_UP)));
        respVo.setPrimaryCrmAssetVal(primaryCrmAssetVal);
        respVo.setPrimaryReceivedPerformances(primaryReceivedPerformances);
        Map<Integer, String> primaryAddedRateMap = getAddedRateMap(primaryCrmAssetVal, primaryReceivedPerformances);
        respVo.setPrimaryAddedRateMap(primaryAddedRateMap);
        // 次要年份
        if (CharSequenceUtil.isNotBlank(reqVo.getMinorYear())) {
            reqVo.setTimeParam(reqVo.getMinorYear());
            // 次要年份客户资产
            List<BizCrmAssetVal> minorCrmAssetVal = performanceGraphMapper.getCrmAssetVal(reqVo);
            // 次要年份到账业绩金额
            List<BizReceivedPerformance> minorReceivedPerformances =
                    performanceGraphMapper.getReceivedPerformances(reqVo);
            respVo.setMinorCrmAssetVal(minorCrmAssetVal);
            respVo.setMinorReceivedPerformances(minorReceivedPerformances);
            Map<Integer, String> minorAddedRateMap = getAddedRateMap(minorCrmAssetVal, minorReceivedPerformances);
            respVo.setMinorAddedRateMap(minorAddedRateMap);
        }

        return BaseResult.ofSuccess(respVo);
    }

    @NotNull
    private static Map<Integer, String> getAddedRateMap(List<BizCrmAssetVal> primaryCrmAssetVal,
                                                        List<BizReceivedPerformance> primaryReceivedPerformances) {
        Map<Integer, String> addedRateMap = new HashMap<>();
        Map<Integer, BigDecimal> primaryCrmAssetValMap = primaryCrmAssetVal.stream()
                .collect(Collectors.toMap(BizCrmAssetVal::getMonth, BizCrmAssetVal::getTotalTransaction));
        Map<Integer, BigDecimal> primaryReceivedPerformancesMap = primaryReceivedPerformances.stream()
                .collect(Collectors.toMap(BizReceivedPerformance::getMonth, BizReceivedPerformance::getReceivedAmount));
        primaryCrmAssetValMap.forEach((k, v) -> {
            if (!NumberUtil.equals(BigDecimal.ZERO, v)) {
                BigDecimal amount = primaryReceivedPerformancesMap.get(k);
                BigDecimal divide = amount.divide(v, RoundingMode.HALF_UP);
                addedRateMap.put(k, divide.toString());
            } else {
                addedRateMap.put(k, BigDecimal.ZERO.toString());
            }
        });
        return addedRateMap;
    }
}
