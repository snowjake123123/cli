package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizSaleQuotationProductMapper;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.req.pd.BizProductPackageSnapshotReqVo;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.resp.BizProductHistoricalPriceRespExt;
import com.huake.erp.business.vo.resp.BizProductHistoricalPriceRespVo;
import com.huake.erp.business.vo.resp.SaleQuotationPdInfoVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 销售报价单相关产品信息服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Service
@Slf4j
public class BizSaleQuotationProductService extends ServiceImpl<BizSaleQuotationProductMapper,
        BizSaleQuotationProduct> {

    @Resource
    private BizSaleQuotationProductService productService;
    @Resource
    private HttpServletRequest servletRequest;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysExchangeRateService exchangeRateService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private BizProductPackSnapshotService bizProductPackSnapshotService;

    /**
     * 根据产品ID集获取报价单及产品信息
     *
     * @param pdIds          产品ID集
     * @param orgId          组织ID
     * @param sheetTimeBegin 单据日期开始
     * @param sheetTimeEnd   单据日期结束
     * @return 报价单及产品信息
     */
    public List<SaleQuotationPdInfoVo> listOrderPdInfoByPdIds(List<Long> pdIds, Long orgId, Date sheetTimeBegin, Date sheetTimeEnd) {
        if (CollectionUtils.isEmpty(pdIds)) {
            return Collections.emptyList();
        }
        return baseMapper.listOrderPdInfoByPdIds(pdIds, orgId, sheetTimeBegin, sheetTimeEnd);
    }

    /**
     * 批量添加报价单产品信息
     *
     * @param sheetBase         报价单
     * @param quotationProducts 产品信息集合
     * @param lineNum           行号
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(BizSaleQuotationSheetBase sheetBase, List<BizSaleQuotationProduct> quotationProducts, int lineNum) {
        if (CollUtil.isEmpty(quotationProducts)) {
            return;
        }

        for (BizSaleQuotationProduct quotationProduct : quotationProducts) {
            quotationProduct.setCurrencyId(sheetBase.getCurrencyId());
            quotationProduct.setCurrencyName(sheetBase.getCurrencyName());
            //判断quotationProduct的计量单位英文是否为空，如果为空则联查表获取英文名称，给英文名称赋值
            if (StringUtils.isEmpty(quotationProduct.getMeterUnitEnName())) {
                log.info("销售报价单的计量单位英文为空，重新获取产品英文计量单位,报价单ID：{}", quotationProduct.getQuotationId());
                PdInfoDetail saleQuotationProduct = pdInfoDetailService.getById(quotationProduct.getPdId());
                quotationProduct.setMeterUnitEnName(saleQuotationProduct == null ? null : saleQuotationProduct.getMeterUnitEnName());
            }
        }

        for (BizSaleQuotationProduct item : quotationProducts) {
            item.setId(null);
            if (Objects.isNull(item.getLineNum())) {
                item.setLineNum(lineNum++);
            }
            item.setQuotationId(sheetBase.getQuotationId());
            // 计算产品金额
            BigDecimal pdPrice = item.getUnitPrice().multiply(item.getPdNum());
            item.setOrderPrice(DecimalFormatUtil.settingAmountFormat(pdPrice));
            item.setSpuSnapshotId(IdWorker.getId());
        }

        // 存储快照信息
        List<BizProductSpuSnapshot> spuSnapshotList = Lists.newArrayList();
        List<BizProductPackageSnapshotReqVo> pdPackageSnapshotList = new ArrayList<>(quotationProducts.size());
        for (BizSaleQuotationProduct item : quotationProducts) {
            BizProductSpuSnapshot spuSnapshot = BeanUtil.copyProperties(item, BizProductSpuSnapshot.class);
            spuSnapshot.setSnapshotOrderId(sheetBase.getQuotationId());
            spuSnapshot.setSnapshotOrderType(BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue());
            spuSnapshot.setOrgId(sheetBase.getOrgId());
            spuSnapshot.setTenantId(item.getTenantId());
            spuSnapshot.setCreateTime(new Date());
            spuSnapshotList.add(spuSnapshot);
            // 组装产品包装快照信息
            if (ObjectUtil.isNotNull(item.getPdPackageId())) {
                BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                BeanUtils.copyProperties(item, snapshotReqVo);
                long pdPackageSnapshotId = IdWorker.getId();
                item.setPackageSnapshotId(pdPackageSnapshotId);

                snapshotReqVo.setOrderId(sheetBase.getQuotationId());
                snapshotReqVo.setOrderType(BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue());
                snapshotReqVo.setPdPackageSnapshotId(pdPackageSnapshotId);
                pdPackageSnapshotList.add(snapshotReqVo);
            }
        }

        productService.saveBatch(quotationProducts);
        productSpuSnapshotService.saveBatch(spuSnapshotList);
        bizProductPackSnapshotService.addPackageSnapshots(pdPackageSnapshotList, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 更新报价单产品信息
     *
     * @param sheetBase         报价单基础信息
     * @param quotationProducts 产品信息集合
     */
    public void updateBatch(BizSaleQuotationSheetBase sheetBase, List<BizSaleQuotationProduct> quotationProducts) {
        List<BizSaleQuotationProduct> dbQuotationProducts = list(new LambdaQueryWrapper<BizSaleQuotationProduct>()
                .eq(BizSaleQuotationProduct::getQuotationId, sheetBase.getQuotationId()));

        // 删除的产品数据
        List<Long> existsIdList = quotationProducts.stream().map(BizSaleQuotationProduct::getId).filter(Objects::nonNull).toList();
        List<BizSaleQuotationProduct> removeProductList = dbQuotationProducts.stream()
                .filter(item -> !existsIdList.contains(item.getId())).toList();
        removeProductByProductList(sheetBase.getQuotationId(), removeProductList);

        int lineNum = 1;
        // 要更新的产品信息
        List<BizSaleQuotationProduct> updateProductList = quotationProducts.stream()
                .filter(item -> existsIdList.contains(item.getId())).toList();

        if (CollUtil.isNotEmpty(updateProductList)) {
            List<BizProductPackageSnapshotReqVo> addPackageSnapshotList = new ArrayList<>(updateProductList.size());
            List<BizProductPackageSnapshotReqVo> updatePackageSnapshotList = new ArrayList<>();
            for (BizSaleQuotationProduct product : updateProductList) {
                product.setLineNum(lineNum++);
                if (ObjectUtil.isNull(product.getPackageSnapshotId()) && ObjectUtil.isNotNull(product.getPdPackageId())) {
                    BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                    BeanUtils.copyProperties(product, snapshotReqVo);
                    long pdPackageSnapshotId = IdWorker.getId();
                    product.setPackageSnapshotId(pdPackageSnapshotId);

                    snapshotReqVo.setOrderId(sheetBase.getQuotationId());
                    snapshotReqVo.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                    snapshotReqVo.setPdPackageSnapshotId(pdPackageSnapshotId);
                    addPackageSnapshotList.add(snapshotReqVo);
                }
                if (ObjectUtil.isNotNull(product.getPackageSnapshotId())) {
                    BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                    BeanUtils.copyProperties(product, snapshotReqVo);
                    snapshotReqVo.setPdPackageSnapshotId(product.getPackageSnapshotId());
                    updatePackageSnapshotList.add(snapshotReqVo);
                }
            }
            updateBatchById(updateProductList);
            bizProductPackSnapshotService.addPackageSnapshots(addPackageSnapshotList, SecurityUtil.getUser().getOrgId());
            bizProductPackSnapshotService.updatePackageSnapshots(updatePackageSnapshotList);
        }

        // 新增的产品数据
        List<BizSaleQuotationProduct> insertBatch = quotationProducts.stream().filter(item -> Objects.isNull(item.getId())).toList();

        insertBatch(sheetBase, insertBatch, lineNum);
    }

//    /**
//     * 获取产品金额合计
//     *
//     * @param quotationProducts 产品信息集合
//     * @return 产品合计金额
//     */
//    public BigDecimal getTotalAmount(List<BizSaleQuotationProduct> quotationProducts) {
//        BigDecimal total = BigDecimal.ZERO;
//        for (BizSaleQuotationProduct item : quotationProducts) {
//            total = total.add(item.getUnitPrice().multiply(item.getPdNum()));
//        }
//        return total;
//    }

    /**
     * 根据报价单id查询相关产品列表
     *
     * @param id 报价单id
     * @return 产品列表
     */
    public BaseResult<Page<BizSaleQuotationProduct>> findListByQuotationId(Long id, PageVO pageVo) {
        Page<BizSaleQuotationProduct> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<BizSaleQuotationProduct> iPage = baseMapper.selectPage(page,
                new LambdaQueryWrapper<BizSaleQuotationProduct>().eq(BizSaleQuotationProduct::getQuotationId, id));
        List<BizSaleQuotationProduct> records = iPage.getRecords();
        // 数据库中查出来的数据没有快照信息，需要手动补上
        copyProductSnapshotInfo(records);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 历史价查询
     *
     * @param reqVo 参数对象
     * @return 产品历史价列表
     */
    public BaseResult<BizProductHistoricalPriceRespExt> queryHistoricalPrice(
            BizProductHistoricalPriceReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<BizProductHistoricalPriceRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        Page<BizProductHistoricalPriceRespVo> ipage = baseMapper.queryHistoricalPrice(page, reqVo);
        // 本位币计算
        List<BizProductHistoricalPriceRespVo> records = ipage.getRecords();
        // 查询全部历史价数据
        List<BizProductHistoricalPriceRespVo> all = baseMapper.queryHistoricalPrice(reqVo);
        // 获取提交时间
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        Set<String> submitDate = all.stream().map(BizProductHistoricalPriceRespVo::getSubmitDate)
                .filter(Objects::nonNull).map(sdf::format).collect(Collectors.toSet());
        submitDate.add(sdf.format(new Date()));
        // 获取本位币
        Set<String> currencyNames = all.stream().map(BizProductHistoricalPriceRespVo::getCurrencyName).collect(Collectors.toSet());
        BizProductHistoricalPriceRespExt respExt = new BizProductHistoricalPriceRespExt();
        respExt.setPdAverageUnitPrice(BigDecimal.ZERO.toString());
        respExt.setPdAverageQuantity(BigDecimal.ZERO.toString());
        if (CollUtil.isNotEmpty(all)) {
            // 本位币两跳口径：原币→CNY→本位（CNY 本位组织退化为原一跳，行为不变）
            String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
            if (!SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(baseCurrency)) {
                currencyNames.add(baseCurrency);
            }
            // 获取对应汇率
            Map<String, BigDecimal> rateMap = exchangeRateService.listBySubmitDateAndCurrency(submitDate, currencyNames);
            BigDecimal totalBaseAmount = BigDecimal.ZERO;
            BigDecimal totalPdNum = BigDecimal.ZERO;
            for (BizProductHistoricalPriceRespVo i : all) {
                BigDecimal baseAmount = getStandardCurrencyAmount(i, sdf, rateMap, baseCurrency);
                totalBaseAmount = totalBaseAmount.add(baseAmount);
                i.setTotalBaseCurrencyAmount(baseAmount.toString());
                if (i.getPdNum() != null) {
                    totalPdNum = totalPdNum.add(new BigDecimal(i.getPdNum()));
                }
            }
            // 计算平均数量\平均单价
            if (totalPdNum.compareTo(BigDecimal.ZERO) != 0) {
                BigDecimal pdAverageUnitPrice = settingAmountFormat(totalBaseAmount.divide(totalPdNum, 7, RoundingMode.DOWN));
                respExt.setPdAverageUnitPrice(pdAverageUnitPrice.toString());
            }
            BigDecimal pdAverageQuantity = settingAmountFormat(totalPdNum.divide(new BigDecimal(all.size()), 7, RoundingMode.DOWN));
            respExt.setPdAverageQuantity(pdAverageQuantity.toString());
            records.forEach(i -> {
                BigDecimal baseAmount = getStandardCurrencyAmount(i, sdf, rateMap, baseCurrency);
                i.setTotalBaseCurrencyAmount(baseAmount.toString());
            });
        }
        respExt.setPriceRespVoPage(ipage);
        return BaseResult.ofSuccess(respExt);
    }

    @NotNull
    private BigDecimal getStandardCurrencyAmount(BizProductHistoricalPriceRespVo i, SimpleDateFormat sdf, Map<String, BigDecimal> rateMap, String baseCurrency) {
        if (Objects.isNull(i.getSubmitDate())) {
            log.warn("报价单{}无提交时间，默认当前时间{}", i.getOrderId(), sdf.format(new Date()));
            i.setSubmitDate(new Date());
        }
        return CurrencyRateConvertUtil.convertToBaseWithRateMap(
                i.getCurrencyName(), i.getTotalProductAmount(), i.getSubmitDate(), sdf, rateMap, baseCurrency);
    }

    /**
     * 根据报价单id的集合获取报价单产品信息集合
     *
     * @param ids 报价单id集合
     * @return 报价单产品信息集合
     */
    public BaseResult<List<BizSaleQuotationProduct>> findByQuotationIds(List<Long> ids) {
        List<BizSaleQuotationProduct> quotationProductList =
                baseMapper.selectList(new LambdaQueryWrapper<BizSaleQuotationProduct>()
                        .in(BizSaleQuotationProduct::getQuotationId, ids));
        // 数据库中查出来的数据没有快照信息，需要手动补上
        copyProductSnapshotInfo(quotationProductList);
        return BaseResult.ofSuccess(quotationProductList);
    }

    public BaseResult<Boolean> checkPermission(Long createBy) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user.isOrgGeneralManager()) {
            return BaseResult.ofSuccess();
        }
        if (user.getUserId().equals(createBy)) {
            return BaseResult.ofSuccess();
        }
        String menuKey = servletRequest.getHeader(CommonConstants.MENU_KEY);
        Set<Long> userAuthScopeUser = roleDataPermissionService.getCurrentUserAuthScopeUser(user, menuKey);
        if (userAuthScopeUser.contains(createBy) || userAuthScopeUser.contains(NumberConstants.LONG_ZERO)) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
    }

    public BaseResult<List<SysUser>> funnelCreateBy(Long pdId) {
        List<SysUser> createBy = baseMapper.funnelCreateBy(SecurityUtil.getUser().getOrgId(), pdId);
        return BaseResult.ofSuccess(createBy);
    }

    /**
     * 根据报价单id获取报价单对应的产品信息
     *
     * @param quotationIdList 报价单id
     * @return 报价单产品信息
     */
    public List<BizSaleQuotationProduct> getByQuotationIds(List<Long> quotationIdList) {
        if (CollUtil.isEmpty(quotationIdList)) {
            return Lists.newArrayList();
        }
        List<BizSaleQuotationProduct> quotationProducts = list(new LambdaQueryWrapper<BizSaleQuotationProduct>()
                .in(BizSaleQuotationProduct::getQuotationId, quotationIdList));

        // 数据库中查出来的数据没有快照信息，需要手动补上
        copyProductSnapshotInfo(quotationProducts);
        copyProductPackageSnapshotInfo(quotationProducts);
        return quotationProducts;
    }

    private void copyProductPackageSnapshotInfo(List<BizSaleQuotationProduct> quotationProducts) {
        if (CollUtil.isEmpty(quotationProducts)) {
            return;
        }
        List<Long> packageSnapshotIds = quotationProducts.stream().map(BizSaleQuotationProduct::getPackageSnapshotId).toList();
        List<BizProductPackSnapshot> packageSnapshots = productService.listPackageSnapshotByPackageSnapshotIds(packageSnapshotIds);
        Map<Long, BizProductPackSnapshot> collect = packageSnapshots.stream()
                .collect(Collectors.toMap(BizProductPackSnapshot::getPdPackageSnapshotId, Function.identity(), (k1, k2) -> k1));
        quotationProducts.forEach(i -> {
            if (collect.containsKey(i.getPackageSnapshotId())) {
                BizProductPackSnapshot bizProductPackSnapshot = collect.get(i.getPackageSnapshotId());
                BeanUtils.copyProperties(bizProductPackSnapshot, i);
            }
        });
    }

    /**
     * 销售报价单产品快照信息拷贝
     *
     * @param quotationProducts 销售报价单产品集合
     */
    private void copyProductSnapshotInfo(List<BizSaleQuotationProduct> quotationProducts) {
        if (CollUtil.isEmpty(quotationProducts)) {
            return;
        }
        List<Long> supSnapshotIdList = quotationProducts.stream().map(BizSaleQuotationProduct::getSpuSnapshotId).toList();
        List<BizProductSpuSnapshot> bizProductSpuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(supSnapshotIdList);
        CommonSpuSnapshotConvertUtil.convert(bizProductSpuSnapshots, quotationProducts);
    }

    /**
     * 根据报价单id删除报价单产品信息
     *
     * @param quotationProductList 要删除的报价单产品id
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeProductByProductList(Long id, List<BizSaleQuotationProduct> quotationProductList) {
        if (CollUtil.isEmpty(quotationProductList)) {
            return;
        }

        // 删除关联产品信息
        List<Long> quotationProductIdList = quotationProductList.stream().map(BizSaleQuotationProduct::getId).toList();
        removeBatchByIds(quotationProductIdList);

        // 删除快照信息
        List<Long> spuSnapshotIdList = quotationProductList.stream().map(BizSaleQuotationProduct::getSpuSnapshotId).toList();
        productSpuSnapshotService.removeBatchByIds(spuSnapshotIdList);

        // 删除包装快照信息
        List<Long> packageSnapshotIds = quotationProductList.stream().map(BizSaleQuotationProduct::getPackageSnapshotId).toList();
        bizProductPackSnapshotService.deletePackageSnapshots(packageSnapshotIds, id, BizSourceBillTypeEnum.SALES_QUOTATION_SHEET.getValue());
    }

    public List<BizProductPackSnapshot> listPackageSnapshotByPackageSnapshotIds(List<Long> packageSnapshotIds) {
        if (CollUtil.isEmpty(packageSnapshotIds)) {
            return Lists.newArrayList();
        }
        return bizProductPackSnapshotService.listByIds(packageSnapshotIds);
    }
}
