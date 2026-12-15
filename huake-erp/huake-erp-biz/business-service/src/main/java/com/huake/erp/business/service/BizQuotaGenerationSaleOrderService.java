package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.business.entity.BizSaleQuotationFinance;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.enums.BizOrderDeliveryDateTypeEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.vo.resp.BizDomesticOrderBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderDetailVo;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.entity.buildin.MBaseData;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.model.base.constants.FileConstants.PRODUCT_SPECIFICATION_BOOK;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 报价单生成销售订单临时数据
 *
 * @author kimi
 * @since 2025-08-21
 **/
@Slf4j
@Service
public class BizQuotaGenerationSaleOrderService {
    @Resource
    private CrmCustomerDetailService customerDetailService;
    @Resource
    private SysAuxiliaryService baseAuxiliaryService;
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private SysGeographicalCountryService countryService;
    @Resource
    private BizSaleQuotationSheetService sheetService;
    @Resource
    private BizSaleQuotationProductService productService;
    @Resource
    private BizSaleQuotationExpenseService expenseService;
    @Resource
    private BizSaleQuotationFinanceService financeService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    public BaseResult<Object> getTempSaleOrder(Long id) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();

        BizSaleQuotationSheetBase sheetBase = sheetService.getById(id);
        //非空校验
        if (Objects.isNull(sheetBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        sheetService.checkCanGenerateSaleOrder(id);
        // 产品是否在售
        List<String> pdCodes = productService.getBaseMapper().listProductOnSaleByQuotationIds(CollUtil.toList(id));
        if (CollUtil.isNotEmpty(pdCodes)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.BIZ_PRODUCT_NOT_FOR_SALE, pdCodes);
        }
        // 获取报价单关联产品信息
        List<BizSaleQuotationProduct> quotationProducts = productService.getByQuotationIds(Lists.newArrayList(id));
        Long unused = sheetService.getUnusedCount(quotationProducts);
        if (NumberConstants.LONG_ZERO < unused) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_CONTAINS_UNUSED_PRODUCT);
        }
        // 获取报价单相关费用信息
        List<BizSaleQuotationExpense> quotationExpenses = expenseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizSaleQuotationExpense>()
                        .in(BizSaleQuotationExpense::getQuotationId, id));
        //获取包含赠品单的产品数量
        long count = quotationProducts.stream().filter(item -> ObjectUtil.isNotNull(item.getGiveawayCount())).count();
        BizSaleQuotationFinance finance = financeService.getFinanceByOrderId(id);

        // 获取报价单附件信息
        List<BizFileResp> fullFileByObjId = fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(id), FileObjTypeEnum.QUOTATION_ORDER.getObjType());
        if (NumberConstants.INTEGER_ZERO.equals(sheetBase.getQuotationType())) {
            // 内销
            return BaseResult.ofSuccess(getBizDomesticOrderDetailVo(sheetBase, quotationProducts, quotationExpenses, finance, fullFileByObjId, count, user));
        }
        if (NumberConstants.INTEGER_ONE.equals(sheetBase.getQuotationType())) {
            return BaseResult.ofSuccess(getBizExportOrderDetailVo(sheetBase, quotationProducts, quotationExpenses, finance, fullFileByObjId, count, user));
        }
        return BaseResult.ofSuccess();
    }

    private BizDomesticOrderBaseDetailRespVo buildDomesticBase(BizSaleQuotationSheetBase quotationSheetBase, long count, SecurityUserInfo user, BigDecimal productAmount, BigDecimal costAmount) {
        BizDomesticOrderBaseDetailRespVo baseDetailRespVo = new BizDomesticOrderBaseDetailRespVo();
        baseDetailRespVo.setOrderDate(new Date());
        baseDetailRespVo.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        baseDetailRespVo.setProcessStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseDetailRespVo.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseDetailRespVo.setSource(BizOrderSourceEnum.GENERATE.getValue());
        baseDetailRespVo.setCustomerId(quotationSheetBase.getCustomerId());
        baseDetailRespVo.setOriginalCustomerId(quotationSheetBase.getOriginalCustomerId());
        baseDetailRespVo.setCustomerName(quotationSheetBase.getCustomerName());
        baseDetailRespVo.setCustomerCode(quotationSheetBase.getCustomerCode());
        baseDetailRespVo.setSaleDepartmentId(user.getDeptList().get(0).getDeptId());
        baseDetailRespVo.setSaleDepartment(user.getDeptList().get(0).getDeptName());
        CrmCustomerDetail crmDetail = customerDetailService
                .getCustomerDetailByCustomerId(quotationSheetBase.getCustomerId());
        if (ObjectUtil.isNotNull(crmDetail) && ObjectUtil.isNotNull(crmDetail.getCityName())) {
            baseDetailRespVo.setCustomerCity(crmDetail.getCityName());
        }
        if (count > 0) {
            baseDetailRespVo.setSaleType(4);
        }
        baseDetailRespVo.setCustomerUserId(quotationSheetBase.getContactId());
        baseDetailRespVo.setCustomerUser(quotationSheetBase.getContactName());
        baseDetailRespVo.setCustomerNumber(quotationSheetBase.getContactNum());
        baseDetailRespVo.setCustomerOrderNumber(quotationSheetBase.getCustomerOrderNumber());
        baseDetailRespVo.setCurrencyTypeId(quotationSheetBase.getCurrencyId());
        baseDetailRespVo.setCurrencyType(quotationSheetBase.getCurrencyName());

        baseDetailRespVo.setCreateBy(user.getUserId());
        baseDetailRespVo.setPreparedBy(user.getUserId());
        baseDetailRespVo.setPreparedName(user.getRealName());
        baseDetailRespVo.setSaleCompany(quotationSheetBase.getQuotationUnit());
        baseDetailRespVo.setValidityPeriod(DateUtil.offsetDay(new Date(), 30));
        baseDetailRespVo.setSourceOrderId(quotationSheetBase.getQuotationId());
        baseDetailRespVo.setSourceOrderCode(quotationSheetBase.getSheetCode());
        baseDetailRespVo.setShippingTypeId(quotationSheetBase.getShippingTypeId());
        baseDetailRespVo.setShippingTypeName(quotationSheetBase.getShippingTypeName());
        // 报价单生成内销订单传递总金额
        baseDetailRespVo.setTotalProductAmount(settingAmountFormat(productAmount));
        baseDetailRespVo.setTotalExpensesAmount(settingAmountFormat(costAmount));
        baseDetailRespVo.setTotalOrderAmount(settingAmountFormat(productAmount.add(costAmount)));
        baseDetailRespVo.setRemark(quotationSheetBase.getRemark());
        return baseDetailRespVo;
    }

    private List<BizDomesticOrderProductDetailRespVo> buildProducts(BizSaleQuotationSheetBase sheetBase,
                                                                    List<BizSaleQuotationProduct> quotationProducts) {
        List<BizDomesticOrderProductDetailRespVo> list = new ArrayList<>(quotationProducts.size());
        //插入产品供货商类别
        if (CollUtil.isEmpty(quotationProducts)) {
            return new ArrayList<>();
        }
        for (BizSaleQuotationProduct quotationProduct : quotationProducts) {
            BizDomesticOrderProductDetailRespVo productDetailRespVo = new BizDomesticOrderProductDetailRespVo();
            BeanUtil.copyProperties(quotationProduct, productDetailRespVo);
            productDetailRespVo.setSpuSnapshotId(quotationProduct.getSpuSnapshotId());
            productDetailRespVo.setUnitPrice(settingAmountFormat(quotationProduct.getUnitPrice()));
            productDetailRespVo.setCount(quotationProduct.getPdNum());
            productDetailRespVo.setRemark(quotationProduct.getRemark());
            productDetailRespVo.setQuotationId(quotationProduct.getQuotationId());
            productDetailRespVo.setGiveawayCount(quotationProduct.getGiveawayCount());
            productDetailRespVo.setQuotationCode(sheetBase.getSheetCode());
            productDetailRespVo.setOrderAmount(settingAmountFormat(quotationProduct.getUnitPrice().multiply(productDetailRespVo.getCount())));
            productDetailRespVo.setProductType(SalesOrderProductTypeEnum.STANDARD.getCode());
            list.add(productDetailRespVo);
        }
        return list;
    }

    private List<BizCost> buildCosts(List<BizSaleQuotationExpense> quotationExpenses) {
        List<BizCost> costs = Lists.newArrayList();
        if (CollUtil.isEmpty(quotationExpenses)) {
            return costs;
        }

        List<Long> expenseIdList = quotationExpenses.stream().map(BizSaleQuotationExpense::getExpenseId).distinct().toList();
        List<SysAuxiliary> expense = baseAuxiliaryService.selectListByIds(expenseIdList);
        Map<Long, String> expenseMap = expense.stream()
                .filter(s -> CharSequenceUtil.isNotBlank(s.getEnName()))
                .collect(Collectors.toMap(SysAuxiliary::getId, SysAuxiliary::getEnName));

        for (BizSaleQuotationExpense e : quotationExpenses) {
            BizCost cost = new BizCost();
            cost.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            cost.setCostName(e.getExpenseName());
            cost.setCostEnName(expenseMap.get(e.getExpenseId()));
            cost.setCostId(e.getExpenseId());
            cost.setPaymentMethodId(e.getPaymentId());
            cost.setPaymentMethodName(e.getPaymentName());
            cost.setCurrencyName(e.getCurrency());
            cost.setCollectionUnit(e.getPayee());
            cost.setCostAmount(settingAmountFormat(e.getAmount()));
            cost.setRemarks(e.getRemark());
            costs.add(cost);
        }

        return costs;
    }

    /**
     * 构建财务信息
     *
     * @return
     */
    private BizDomesticOrderFinancialInfo buildFinancialInfo(BizSaleQuotationFinance finance) {
        if (Objects.isNull(finance)) {
            return null;
        }
        BizDomesticOrderFinancialInfo financialInfo = new BizDomesticOrderFinancialInfo();
        BeanUtil.copyProperties(finance, financialInfo);
        financialInfo.setIsTax(finance.getTax());
        return financialInfo;
    }

    private BizDomesticOrderDetailVo getBizDomesticOrderDetailVo(BizSaleQuotationSheetBase sheetBase,
                                                                 List<BizSaleQuotationProduct> quotationProducts,
                                                                 List<BizSaleQuotationExpense> quotationExpenses,
                                                                 BizSaleQuotationFinance finance,
                                                                 List<BizFileResp> fullFileByObjId,
                                                                 long count, SecurityUserInfo user) {

        BizDomesticOrderDetailVo detailVo = new BizDomesticOrderDetailVo();

        //构建产品信息列表
        detailVo.setOrderProducts(buildProducts(sheetBase, quotationProducts));
        //构建费用信息列表
        detailVo.setOrderCosts(buildCosts(quotationExpenses));
        // 构建财务信息
        detailVo.setFinancialInfo(buildFinancialInfo(finance));
        BizDomesticOrderTrade trade = new BizDomesticOrderTrade();
        trade.setDeliveryDate(sheetBase.getDeliveryDate());
        trade.setDeliveryDateType(BizOrderDeliveryDateTypeEnum.SPECIFY_DATE.getValue());
        detailVo.setOrderTrade(trade);
        BigDecimal productAmount = detailVo.getOrderProducts().stream().map(BizDomesticOrderProductDetailRespVo::getOrderAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costAmount = detailVo.getOrderCosts().stream().map(BizCost::getCostAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        //构建基础信息
        detailVo.setOrderBase(buildDomesticBase(sheetBase, count, user, productAmount, costAmount));

        if (CollUtil.isNotEmpty(fullFileByObjId)) {
            List<BizFileResp> specificationBooks = fullFileByObjId.stream().filter(p ->
                    Objects.equals(p.getAuxName(), PRODUCT_SPECIFICATION_BOOK)).toList();
            specificationBooks.forEach(fileResp -> {
                fileResp.setRelatedId(null);
                fileResp.setObjId(null);
                fileResp.setObjType(Long.valueOf(FileObjTypeEnum.DOMESTIC_ORDER.getObjType()));
                fileResp.setCreateTime(new Date());
            });
            detailVo.setFiles(specificationBooks);

        }
        return detailVo;
    }

    private BizExportOrderDetailVo getBizExportOrderDetailVo(BizSaleQuotationSheetBase sheetBase,
                                                             List<BizSaleQuotationProduct> quotationProducts,
                                                             List<BizSaleQuotationExpense> quotationExpenses,
                                                             BizSaleQuotationFinance finance, List<BizFileResp> fullFileByObjId,
                                                             long count,
                                                             SecurityUserInfo user) {
        BizExportOrderDetailVo detailVo = new BizExportOrderDetailVo();
        //构建产品信息列表
        detailVo.setProducts(tranGenerateProductData(sheetBase, quotationProducts));
        //构建费用信息列表
        detailVo.setCosts(tranGenerateExpensesData(quotationExpenses));
        //构建财务信息
        detailVo.setFinance(tranGenerateFinanceData(finance));
        //构建交易信息
        detailVo.setTrade(transGenerateTradeData(sheetBase));
        //构建基础信息
        BigDecimal productAmount = detailVo.getProducts().stream().map(BizExportOrderProductDetailRespVo::getOrderAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costAmount = detailVo.getCosts().stream().map(BizCost::getCostAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        detailVo.setBase(tranGenerateBaseData(sheetBase, count, user, productAmount, costAmount));

        if (CollUtil.isNotEmpty(fullFileByObjId)) {
            List<BizFileResp> specificationBooks = fullFileByObjId.stream().filter(p ->
                    Objects.equals(p.getAuxName(), PRODUCT_SPECIFICATION_BOOK)).toList();
            specificationBooks.forEach(fileResp -> {
                fileResp.setRelatedId(null);
                fileResp.setObjId(null);
                fileResp.setObjType(Long.valueOf(FileObjTypeEnum.EXPORT_ORDER.getObjType()));
                fileResp.setCreateTime(new Date());
            });
            detailVo.setFiles(specificationBooks);

        }
        return detailVo;
    }

    /**
     * 报价单财务信息转换出口订单财务信息
     *
     * @param finance 报价单财务信息
     * @return 出口订单财务信息
     */
    private BizExportOrderFinance tranGenerateFinanceData(BizSaleQuotationFinance finance) {
        if (Objects.isNull(finance)) {
            return null;
        }
        BizExportOrderFinance result = new BizExportOrderFinance();
        BeanUtil.copyProperties(finance, result);
        return result;
    }

    /**
     * 报价单费用信息转换出口订单交易信息
     *
     * @param sheetBase 报价单基本信息
     * @return 出口订单交易信息
     */
    private BizExportOrderTrade transGenerateTradeData(BizSaleQuotationSheetBase sheetBase) {

        BizExportOrderTrade trade = new BizExportOrderTrade();
        trade.setDeliveryDate(sheetBase.getDeliveryDate());
        trade.setDeliveryDateType(BizOrderDeliveryDateTypeEnum.SPECIFY_DATE.getValue());

        // 港口英文数据设置
        List<Long> portIdList = Lists.newArrayList(sheetBase.getShippingPortId(), sheetBase.getUnloadingPortId())
                .stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isNotEmpty(portIdList)) {
            // 港口数据获取
            Map<Long, SysBaseData> sysBaseDataMap = baseDataService.selectListByIds(portIdList)
                    .stream().collect(Collectors.toMap(SysBaseData::getBaseDataId, Function.identity()));
            // 装运港口
            if (Objects.nonNull(sheetBase.getShippingPortId()) && sysBaseDataMap.containsKey(sheetBase.getShippingPortId())) {
                SysBaseData sysBaseData = sysBaseDataMap.get(sheetBase.getShippingPortId());
                trade.setPortShipmentId(sheetBase.getShippingPortId());
                trade.setPortShipmentCnName(sheetBase.getShippingPortName());
                trade.setPortShipmentEnName(sysBaseData.getEnName());
            }
            // 目的港口
            if (Objects.nonNull(sheetBase.getUnloadingPortId()) && sysBaseDataMap.containsKey(sheetBase.getUnloadingPortId())) {
                SysBaseData sysBaseData = sysBaseDataMap.get(sheetBase.getUnloadingPortId());
                trade.setDestinationPortId(sheetBase.getUnloadingPortId());
                trade.setDestinationPortCnName(sheetBase.getUnloadingPortName());
                trade.setDestinationPortEnName(sysBaseData.getEnName());
            }
        }

        // 国家英文名称设置
        if (Objects.nonNull(sheetBase.getDestinationCountryId())) {
            SysGeographicalCountry country = countryService.getById(sheetBase.getDestinationCountryId());
            trade.setDestinationCountryId(sheetBase.getDestinationCountryId());
            trade.setDestinationCountryCnName(country.getCname());
            trade.setDestinationCountryEnName(country.getName());
        }

        // 贸易术语
        if (Objects.nonNull(sheetBase.getTradTermId())) {
            trade.setTradeTerm(Math.toIntExact(sheetBase.getTradTermId()));
        }
        return trade;
    }

    /**
     * 报价单费用信息转换出口订单费用信息
     *
     * @param expenses 报价单费用信息
     * @return 出口订单费用信息
     */
    private List<BizCost> tranGenerateExpensesData(List<BizSaleQuotationExpense> expenses) {
        List<BizCost> costs = Lists.newArrayList();
        if (CollUtil.isEmpty(expenses)) {
            return costs;
        }

        List<Long> expenseIdList = expenses.stream().map(BizSaleQuotationExpense::getExpenseId).distinct().toList();
        //费用信息查询，从辅助资料查询,之前从基础资料迁移到辅助资料，表也需要迁移
        List<SysAuxiliary> expense = baseAuxiliaryService.selectListByIds(expenseIdList);
        Map<Long, String> expenseMap = expense.stream()
                .filter(s -> CharSequenceUtil.isNotBlank(s.getEnName()))
                .collect(Collectors.toMap(SysAuxiliary::getId, SysAuxiliary::getEnName));
        for (BizSaleQuotationExpense saleQuotation : expenses) {
            BizCost cost = new BizCost();
            cost.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            cost.setCostName(saleQuotation.getExpenseName());
            cost.setCostEnName(expenseMap.get(saleQuotation.getExpenseId()));
            cost.setCostId(saleQuotation.getExpenseId());
            cost.setPaymentMethodId(saleQuotation.getPaymentId());
            cost.setPaymentMethodName(saleQuotation.getPaymentName());
            cost.setCollectionUnit(saleQuotation.getPayee());
            cost.setCostAmount(settingAmountFormat(saleQuotation.getAmount()));
            cost.setRemarks(saleQuotation.getRemark());
            cost.setCurrencyName(saleQuotation.getCurrency());
            costs.add(cost);
        }
        return costs;
    }

    /**
     * 报价单产品信息转换出口订单产品信息
     *
     * @param sheetBase 报价单基本信息
     * @param products  报价单产品信息
     * @return 出口订单产品信息
     */
    private List<BizExportOrderProductDetailRespVo> tranGenerateProductData(BizSaleQuotationSheetBase sheetBase,
                                                                            List<BizSaleQuotationProduct> products) {
        List<BizExportOrderProductDetailRespVo> list = Lists.newArrayList();
        //插入产品供货商类别
        if (CollUtil.isEmpty(products)) {
            return CollUtil.newArrayList();
        }
        for (BizSaleQuotationProduct product : products) {
            BizExportOrderProductDetailRespVo bizExportOrderProduct = new BizExportOrderProductDetailRespVo();
            BeanUtil.copyProperties(product, bizExportOrderProduct);
            bizExportOrderProduct.setSpuSnapshotId(product.getSpuSnapshotId());
            bizExportOrderProduct.setUnitPrice(settingAmountFormat(product.getUnitPrice()));
            bizExportOrderProduct.setQuantity(product.getPdNum());
            bizExportOrderProduct.setReceiptQuantity(BigDecimal.ZERO);
            bizExportOrderProduct.setNormalOutboundQuantity(BigDecimal.ZERO);
            bizExportOrderProduct.setRemark(product.getRemark());
            bizExportOrderProduct.setGiveawayCount(product.getGiveawayCount());
            bizExportOrderProduct.setOrderAmount(settingAmountFormat(bizExportOrderProduct.getUnitPrice().multiply(bizExportOrderProduct.getQuantity())));
            bizExportOrderProduct.setProductType(SalesOrderProductTypeEnum.STANDARD.getCode());

            if (Objects.nonNull(sheetBase)) {
                bizExportOrderProduct.setCurrencyName(sheetBase.getCurrencyName());
                bizExportOrderProduct.setQuotationId(sheetBase.getQuotationId());
                bizExportOrderProduct.setQuotationCode(sheetBase.getSheetCode());
                bizExportOrderProduct.setQuotationValidity(sheetBase.getQuotationValidity());
            }
            list.add(bizExportOrderProduct);
        }
        return list;
    }

    /**
     * 报价单转换出口订单基本信息
     *
     * @param bizSaleQuotationSheetBase 报价单基本信息
     * @param productAmount             产品金额
     * @param costAmount                费用金额
     * @return 出口订单基本信息
     */
    private BizExportOrderVo tranGenerateBaseData(BizSaleQuotationSheetBase bizSaleQuotationSheetBase,
                                                  long count, SecurityUserInfo user, BigDecimal productAmount, BigDecimal costAmount) {
        BizExportOrderVo result = new BizExportOrderVo();
        result.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        result.setSource(BizOrderSourceEnum.GENERATE.getValue());
        result.setDocumentDate(new Date());
        result.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        result.setCustomerId(bizSaleQuotationSheetBase.getCustomerId());
        result.setOriginalCustomerId(bizSaleQuotationSheetBase.getOriginalCustomerId());
        result.setCustomerCode(bizSaleQuotationSheetBase.getCustomerCode());
        result.setCustomerName(bizSaleQuotationSheetBase.getCustomerName());
        result.setCustomerCountryName(bizSaleQuotationSheetBase.getCountryName());
        result.setDeptId(user.getDeptList().get(0).getDeptId());
        result.setDeptName(user.getDeptList().get(0).getDeptName());
        result.setContactId(bizSaleQuotationSheetBase.getContactId());
        result.setContactName(bizSaleQuotationSheetBase.getContactName());
        result.setContactPhone(bizSaleQuotationSheetBase.getContactNum());
        result.setCustomerOrderNumber(bizSaleQuotationSheetBase.getCustomerOrderNumber());
        result.setCurrencyId(bizSaleQuotationSheetBase.getCurrencyId());
        result.setCurrencyName(bizSaleQuotationSheetBase.getCurrencyName());
        result.setOrgName(bizSaleQuotationSheetBase.getQuotationUnit());
        result.setRemark(bizSaleQuotationSheetBase.getRemark());
        result.setDeliveryDate(bizSaleQuotationSheetBase.getDeliveryDate());
        result.setCreateBy(user.getUserId());
        result.setCreateName(user.getRealName());
        result.setPreparedBy(user.getUserId());
        result.setPreparedName(user.getRealName());
        result.setOrgId(bizSaleQuotationSheetBase.getOrgId());
        result.setOrderValidityPeriod(DateUtil.offsetDay(new Date(), 30));
        result.setSourceOrderId(bizSaleQuotationSheetBase.getQuotationId());
        result.setSourceOrderCode(bizSaleQuotationSheetBase.getSheetCode());
        result.setShippingTypeId(bizSaleQuotationSheetBase.getShippingTypeId());
        result.setShippingTypeName(bizSaleQuotationSheetBase.getShippingTypeName());
        // 报价单生成出口订单传递金额总计
        result.setTotalProductAmount(settingAmountFormat(productAmount));
        result.setTotalExpensesAmount(settingAmountFormat(costAmount));
        result.setTotalOrderAmount(settingAmountFormat(result.getTotalProductAmount().add(result.getTotalExpensesAmount())));
        if (ObjectUtil.isNotNull(result.getShippingTypeId())) {
            MBaseData shippingType = baseDataService.selectOneById(result.getShippingTypeId());
            if (Objects.nonNull(shippingType)) {
                result.setShippingTypeEnName(shippingType.getEnName());
            }
        }

        if (count > 0) {
            result.setSaleType(4);
        }
        return result;
    }
}
