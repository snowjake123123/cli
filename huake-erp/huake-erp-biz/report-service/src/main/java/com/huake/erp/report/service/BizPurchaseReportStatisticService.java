package com.huake.erp.report.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.vo.req.BizPurchaseReportVo;
import com.huake.erp.business.vo.resp.BizPurchaseReportBaseResp;
import com.huake.erp.business.vo.resp.BizPurchaseReportSpuResp;
import com.huake.erp.business.vo.resp.BizPurchaseReportSumResp;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHDateComparisonUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.report.dao.BizPdPurchaseStatisticMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.setBigDecimalScale;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 采购订单分析统计业务
 *
 * @author kimi
 * @since 2023-12-06
 **/
@Slf4j
@Service
public class BizPurchaseReportStatisticService {
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BizPdPurchaseStatisticMapper pdPurchaseStatisticMapper;

    /**
     * 汇总统计
     *
     * @param reportVo 查询条件
     * @return {@link BaseResult }<{@link BizPurchaseReportSumResp }>
     */
    public BaseResult<BizPurchaseReportSumResp> sum(BizPurchaseReportVo reportVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setReqVoUser(reportVo, user);
        if (CollUtil.isNotEmpty(reportVo.getBrandIds()) && (reportVo.getBrandIds().contains(null))) {
            reportVo.setBrandContainNull(true);
            reportVo.setBrandIds(reportVo.getBrandIds().stream().filter(Objects::nonNull).toList());
        }
        if (CollUtil.isNotEmpty(reportVo.getSupplierIds()) && (reportVo.getSupplierIds().contains(null))) {
            reportVo.setSupplierContainNull(true);
            reportVo.setSupplierIds(reportVo.getSupplierIds().stream().filter(Objects::nonNull).toList());
        }
        // 本期日期
        Date startDate = reportVo.getStartDate();
        Date endDate = Objects.isNull(reportVo.getEndDate()) ? null : DateUtil.endOfDay(reportVo.getEndDate());
        CompletableFuture<BizPurchaseReportSumResp> purchaseCurrentFuture = calculateTotalData(reportVo, user);
        // 同比日期
        Date yoyStartDate = Objects.isNull(startDate) ? null : JHDateComparisonUtils.getYearOverYearDate(startDate);
        Date yoyEndDate = Objects.isNull(endDate) ? null : JHDateComparisonUtils.getYearOverYearDate(endDate);
        BizPurchaseReportVo yearReportVo = new BizPurchaseReportVo();
        BeanUtil.copyProperties(reportVo, yearReportVo);
        yearReportVo.setStartDate(yoyStartDate);
        yearReportVo.setEndDate(yoyEndDate);
        CompletableFuture<BizPurchaseReportSumResp> purchaseYearFuture = calculateTotalData(yearReportVo, user);
        // 环比日期
        Date chainStartDate = Objects.isNull(startDate) ? null : JHDateComparisonUtils.getMonthOverMonthDate(startDate);
        Date chainEndDate = Objects.isNull(endDate) ? null : JHDateComparisonUtils.getMonthOverMonthDate(endDate);
        BizPurchaseReportVo chainReportVo = new BizPurchaseReportVo();
        BeanUtil.copyProperties(reportVo, chainReportVo);
        chainReportVo.setStartDate(chainStartDate);
        chainReportVo.setEndDate(chainEndDate);
        CompletableFuture<BizPurchaseReportSumResp> purchaseChainFuture = calculateTotalData(chainReportVo, user);
        // 使用 allOf 等待所有任务完成
        CompletableFuture<Void> allFutures = CompletableFuture.allOf(purchaseCurrentFuture, purchaseYearFuture, purchaseChainFuture);
        // 使用 thenApply 组合结果
        CompletableFuture<BizPurchaseReportSumResp> combinedFuture = allFutures.thenApply(v -> {
            BizPurchaseReportSumResp result = new BizPurchaseReportSumResp();
            BizPurchaseReportSumResp purchaseCurrentSum = purchaseCurrentFuture.join();
            BizPurchaseReportSumResp purchaseYearSum = purchaseYearFuture.join();
            BizPurchaseReportSumResp purchaseChainSum = purchaseChainFuture.join();
            // 当期
            if (Objects.isNull(purchaseCurrentSum)) {
                return result;
            }
            BeanUtils.copyProperties(purchaseCurrentSum, result);
            BigDecimal purchaseAmount = purchaseCurrentSum.getPurchaseAmount();
            BigDecimal purchaseNum = purchaseCurrentSum.getPurchaseNum();
            BigDecimal returnNum = purchaseCurrentSum.getReturnNum();
            Integer purchaseCount = purchaseCurrentSum.getPurchaseCount();
            // 同比
            if (Objects.isNull(purchaseYearSum)) {
                purchaseYearSum = new BizPurchaseReportSumResp();
            }
            BigDecimal purchaseAmountYear = purchaseYearSum.getPurchaseAmount();
            BigDecimal purchaseNumYear = purchaseYearSum.getPurchaseNum();
            BigDecimal returnNumYear = purchaseYearSum.getReturnNum();
            Integer purchaseCountYear = purchaseYearSum.getPurchaseCount();
            result.setPurchaseAmountYear(calculateBigDecimal(purchaseAmount, purchaseAmountYear));
            result.setPurchaseNumYear(calculateBigDecimal(purchaseNum, purchaseNumYear));
            result.setReturnNumYear(calculateBigDecimal(returnNum, returnNumYear));
            result.setPurchaseCountYear(calculateInt(purchaseCount, purchaseCountYear));
            // 环比
            if (Objects.isNull(purchaseChainSum)) {
                purchaseChainSum = new BizPurchaseReportSumResp();
            }
            BigDecimal purchaseAmountChain = purchaseChainSum.getPurchaseAmount();
            BigDecimal purchaseNumChain = purchaseChainSum.getPurchaseNum();
            BigDecimal returnNumChain = purchaseChainSum.getReturnNum();
            Integer purchaseCountChain = purchaseChainSum.getPurchaseCount();
            result.setPurchaseAmountChain(calculateBigDecimal(purchaseAmount, purchaseAmountChain));
            result.setPurchaseNumChain(calculateBigDecimal(purchaseNum, purchaseNumChain));
            result.setReturnNumChain(calculateBigDecimal(returnNum, returnNumChain));
            result.setPurchaseCountChain(calculateInt(purchaseCount, purchaseCountChain));
            return result;
        });
        BizPurchaseReportSumResp finalResult;
        try {
            finalResult = combinedFuture.get();
            // 小数点处理
            finalResult.setPurchaseAmount(settingAmountFormat(finalResult.getPurchaseAmount()));
        } catch (InterruptedException | ExecutionException e) {
            e.printStackTrace();
            return BaseResult.ofFail(BusinessCenterErrorCode.STATISTIC_ERROR_CODE_REPEAT);
        }
        return BaseResult.ofSuccess(finalResult);
    }

    /**
     * 多线程获取并统计
     *
     * @param reportVo 请求参数
     * @param user     用户信息
     * @return {@link CompletableFuture }<{@link BizPurchaseReportSumResp }>
     */
    private CompletableFuture<BizPurchaseReportSumResp> calculateTotalData(BizPurchaseReportVo reportVo, SecurityUserInfo user) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return pdPurchaseStatisticMapper.sumStatistic(reportVo);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);
    }

    public Page<BizPurchaseReportSpuResp> pagePurchasePdSpuStatistic(BizPurchaseReportVo reqVo) {
        Page<BizPurchaseReportSpuResp> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取权限范围的采购订单产品统计信息
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);
        // 3. 为每个切片创建异步处理任务
        setReqVoUser(reqVo, user);
        if (CollUtil.isNotEmpty(reqVo.getBrandIds()) && (reqVo.getBrandIds().contains(null))) {
            reqVo.setBrandContainNull(true);
            reqVo.setBrandIds(reqVo.getBrandIds().stream().filter(Objects::nonNull).toList());
        }
        if (CollUtil.isNotEmpty(reqVo.getSupplierIds()) && (reqVo.getSupplierIds().contains(null))) {
            reqVo.setSupplierContainNull(true);
            reqVo.setSupplierIds(reqVo.getSupplierIds().stream().filter(Objects::nonNull).toList());
        }
        Page<BizPurchaseReportSpuResp> spuRespPage = pdPurchaseStatisticMapper.pagePurchasePdSpuStatistic(page, reqVo);
        List<BizPurchaseReportSpuResp> records = spuRespPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            reqVo.setPdIds(records.stream().map(BizPurchaseReportSpuResp::getPdId).toList());
            List<BizPurchaseReportBaseResp> bizPurchaseReportBaseResps = skuListStatistic(reqVo, config);
            Map<Long, List<BizPurchaseReportBaseResp>> skuMap = new HashMap<>(records.size());
            if (CollUtil.isNotEmpty(bizPurchaseReportBaseResps)) {
                skuMap = bizPurchaseReportBaseResps.stream()
                        .collect(Collectors.groupingBy(BizPurchaseReportBaseResp::getPdId));
            }
            for (BizPurchaseReportSpuResp r : records) {
                r.setMaxPrice(setBigDecimalScale(r.getMaxPrice(), config));
                r.setMinPrice(setBigDecimalScale(r.getMinPrice(), config));
                r.setPurchaseAmount(setBigDecimalScale(r.getPurchaseAmount(), config));
                r.setSkuList(skuMap.get(r.getPdId()));
            }
        }
        return spuRespPage;
    }

    public List<BizPurchaseReportBaseResp> skuListStatistic(BizPurchaseReportVo reqVo, SysDecimalRespVo config) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取权限范围的采购订单产品统计信息
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        setReqVoUser(reqVo, user);
        if (CollUtil.isNotEmpty(reqVo.getBrandIds()) && (reqVo.getBrandIds().contains(null))) {
            reqVo.setBrandContainNull(true);
            reqVo.setBrandIds(reqVo.getBrandIds().stream().filter(Objects::nonNull).toList());
        }
        if (CollUtil.isNotEmpty(reqVo.getSupplierIds()) && (reqVo.getSupplierIds().contains(null))) {
            reqVo.setSupplierContainNull(true);
            reqVo.setSupplierIds(reqVo.getSupplierIds().stream().filter(Objects::nonNull).toList());
        }
        List<BizPurchaseReportBaseResp> skuResps = pdPurchaseStatisticMapper.listPurchaseBySupplierStatistic(reqVo);
        if (CollUtil.isNotEmpty(skuResps)) {
            setPurchaseReportBaseRespBigDecimal(skuResps, config);
        }
        return skuResps;
    }

    public List<DownListVo> funnelBrand(BizPurchaseReportVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取权限范围的采购订单产品统计信息
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        setReqVoUser(reqVo, user);
        return pdPurchaseStatisticMapper.funnelBrand(reqVo);
    }

    public List<DownListVo> funnelSupplier(BizPurchaseReportVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 获取权限范围的采购订单产品统计信息
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
        setReqVoUser(reqVo, user);
        return pdPurchaseStatisticMapper.funnelSupplier(reqVo);
    }

    public List<Long> getPermissionPdIds() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return pdPurchaseStatisticMapper.queryPermissionPdIdList(user.getUserId(), user.getOrgId(), user.isOrgGeneralManager());
    }

    public List<Long> getPermissionPdIds2() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return pdInfoSpuTwoService.queryPermissionPdIdList();
    }

    public void setRecordsBigDecimal(List<BizPurchaseReportSpuResp> records) {
        for (BizPurchaseReportSpuResp record : records) {
            record.setMaxPrice(settingAmountFormat(record.getMaxPrice()));
            record.setMinPrice(settingAmountFormat(record.getMinPrice()));
            record.setPurchaseAmount(settingAmountFormat(record.getPurchaseAmount()));
            record.setAvgPrice(settingAmountFormat(record.getAvgPrice()));
        }
    }

    public void setPurchaseReportBaseRespBigDecimal(List<BizPurchaseReportBaseResp> records, SysDecimalRespVo config) {
        for (BizPurchaseReportBaseResp record : records) {
            record.setMaxPrice(setBigDecimalScale(record.getMaxPrice(), config));
            record.setMinPrice(setBigDecimalScale(record.getMinPrice(), config));
            record.setPurchaseAmount(setBigDecimalScale(record.getPurchaseAmount(), config));
            record.setAvgPrice(setBigDecimalScale(record.getAvgPrice(), config));
        }
    }

    public BigDecimal calculateBigDecimal(BigDecimal numerator, BigDecimal denominator) {
        if (Objects.isNull(numerator) || Objects.isNull(denominator)) {
            return null;
        }
        BigDecimal subtract = numerator.subtract(denominator);
        return subtract.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : (denominator.compareTo(BigDecimal.ZERO) == 0 ?
                null : subtract.divide(denominator, NumberConstants.SIX, RoundingMode.HALF_UP)
                .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.SIX, RoundingMode.HALF_UP));
    }

    public BigDecimal calculateInt(Integer numerator, Integer denominator) {
        if (Objects.isNull(numerator) || Objects.isNull(denominator)) {
            return null;
        }
        int subtract = numerator - denominator;
        return subtract == NumberConstants.ZERO ? BigDecimal.ZERO :
                (denominator == NumberConstants.ZERO ? null : new BigDecimal(subtract)
                        .divide(new BigDecimal(denominator), NumberConstants.SIX, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.SIX, RoundingMode.HALF_UP));
    }

    public void setReqVoUser(BizPurchaseReportVo reqVo, SecurityUserInfo user) {
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setIsOrgGeneralManager(user.isOrgGeneralManager());
    }
}
