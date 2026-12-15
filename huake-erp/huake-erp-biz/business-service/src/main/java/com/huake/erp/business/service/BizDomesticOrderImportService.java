package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.business.dao.BizDomesticOrderBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.util.BizDomesticBaseImportValidUtil;
import com.huake.erp.business.util.BizDomesticCostImportValidUtil;
import com.huake.erp.business.util.BizDomesticProductImportValidUtil;
import com.huake.erp.business.util.BizDomesticTransPlanImportValidUtil;
import com.huake.erp.business.vo.req.BizDomesticBaseImportVo;
import com.huake.erp.business.vo.req.BizDomesticCostImportVo;
import com.huake.erp.business.vo.req.BizDomesticProductImportVo;
import com.huake.erp.business.vo.req.BizDomesticTransPlanImportVo;
import com.huake.erp.business.vo.req.BizProductionBaseImportVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysOrderClause;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.system.service.SysOrderClauseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 内销订单服务层
 *
 * @author jiangzc
 * @since 2023-03-03
 */
@Service
@Slf4j
public class BizDomesticOrderImportService extends ServiceImpl<BizDomesticOrderBaseMapper, BizDomesticOrderBase> {

    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private BizDomesticOrderTradeService tradeService;
    @Resource
    private BizDomesticOrderFinancialInfoService financialInfoService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizOrderTransPlanCardService transPlanCardService;
    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private BizDomesticBaseImportValidUtil domesticBaseImportValidUtil;
    @Resource
    private BizDomesticProductImportValidUtil domesticProductImportValidUtil;
    @Resource
    private BizDomesticCostImportValidUtil domesticCostImportValidUtil;
    @Resource
    private BizDomesticTransPlanImportValidUtil domesticTransPlanImportValidUtil;
    @Resource
    private SysContactService contactService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysOrderClauseService orderClauseService;
    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private BpCarrierArchivesService carrierArchivesService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @NotNull
    private static BizOrderTransPlan buildTransPlan(BizDomesticTransPlanImportVo transPlanData,
                                                    SecurityUserInfo user) {
        BizOrderTransPlan transPlan = new BizOrderTransPlan();
        transPlan.setTransportationModeId(transPlanData.getTransportationModeId());
        transPlan.setRecipient(transPlanData.getRecipient());
        transPlan.setAddressee(transPlanData.getAddressee());
        transPlan.setReceivingNumber(transPlanData.getReceivingNumber());
        transPlan.setReceivingAddress(transPlanData.getReceivingAddress());
        transPlan.setPostalCode(transPlanData.getPostalCode());
        transPlan.setTrackingNumber(transPlanData.getTrackingNumber());
        transPlan.setTransportId(transPlanData.getTransportId());
        transPlan.setTransportName(transPlanData.getTransportName());
        transPlan.setCarrierId(transPlanData.getCarrierId());
        transPlan.setCarrierName(transPlanData.getCarrierName());
        transPlan.setContactPerson(transPlanData.getContactPerson());
        transPlan.setContactNumber(transPlanData.getContactNumber());
        transPlan.setRemark(transPlanData.getRemark());
        transPlan.setTenantId(user.getTenantId());
        // create_time 是本位币切换重算的业务日期锚（GGXM-2285），该链路直连 saveBatch
        // 不经 saveCardAndPlan 兜底，导入时必须显式落值
        transPlan.setCreateTime(new Date());
        return transPlan;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> excelImport(MultipartFile file, HttpServletResponse response) {
        ExcelImportVo importVo = new ExcelImportVo();
        importVo.setSheetNo(0);
        importVo.setClazz(BizProductionBaseImportVo.class);
        importVo.setDataRowIndex(NumberConstants.THREE);
        List<BizDomesticBaseImportVo> baseDatas = ExcelImportUtil.read(file,
                importVo, domesticBaseImportValidUtil, response);
        if (CollUtil.isEmpty(baseDatas)) {
            return BaseResult.ofFail(CommonErrorCode.INFORMATION_IN_THE_IMPORTED_SHEET_DOMESTIC_SALES_ORDERS_IS_INCORRECT);
        }

        importVo.setSheetNo(1);
        importVo.setClazz(BizDomesticProductImportVo.class);
        importVo.setDataRowIndex(NumberConstants.FOUR);
        List<BizDomesticProductImportVo> productDatas = ExcelImportUtil.read(file,
                importVo, domesticProductImportValidUtil, response);
        if (CollUtil.isEmpty(productDatas)) {
            return BaseResult.ofFail(CommonErrorCode.INFORMATION_IN_THE_IMPORTED_SHEET_PRODUCT_INFORMATION_IS_INCORRECT);
        }

        importVo.setSheetNo(2);
        importVo.setClazz(BizDomesticProductImportVo.class);
        importVo.setDataRowIndex(NumberConstants.FOUR);
        List<BizDomesticCostImportVo> costDatas = ExcelImportUtil.read(file,
                importVo, domesticCostImportValidUtil, response);
        if (CollUtil.isEmpty(productDatas)) {
            return BaseResult.ofFail(CommonErrorCode.INFORMATION_IN_THE_IMPORTED_SHEET_EXPENSE_INFORMATION_IS_INCORRECT);
        }

        importVo.setSheetNo(3);
        importVo.setClazz(BizDomesticProductImportVo.class);
        importVo.setDataRowIndex(NumberConstants.FOUR);
        List<BizDomesticTransPlanImportVo> transPlanDatas = ExcelImportUtil.read(file,
                importVo, domesticTransPlanImportValidUtil, response);
        if (CollUtil.isEmpty(productDatas)) {
            return BaseResult.ofFail(CommonErrorCode.INFORMATION_IN_THE_IMPORTED_SHEET_TRANSPORTATION_PLAN_IS_INCORRECT);
        }
        //校验参数于数据库中是否存在
        BaseResult<Object> baseResult = checkFromDatabase(baseDatas, productDatas, costDatas, transPlanDatas);
        if (Objects.isNull(baseResult) || !baseResult.isSuccess()) {
            return baseResult;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        buildImportInfoAndSave(baseDatas, productDatas, costDatas, transPlanDatas, user);

        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public void buildImportInfoAndSave(List<BizDomesticBaseImportVo> baseDatas,
                                       List<BizDomesticProductImportVo> productDatas,
                                       List<BizDomesticCostImportVo> costDatas,
                                       List<BizDomesticTransPlanImportVo> transPlanDatas,
                                       SecurityUserInfo user) {
        List<BizDomesticOrderBase> orderBases = new ArrayList<>();
        List<BizDomesticOrderTrade> orderTrades = new ArrayList<>();
        List<BizDomesticOrderFinancialInfo> orderFinancialInfos = new ArrayList<>();
        for (BizDomesticBaseImportVo baseData : baseDatas) {
            BizDomesticOrderBase orderBase = buildOrderBase(baseData, user);
            orderBases.add(orderBase);

            //交易信息
            BizDomesticOrderTrade orderTrade = buildOrderTrade(baseData, orderBase);
            orderTrades.add(orderTrade);

            //财务信息
            BizDomesticOrderFinancialInfo orderFinancialInfo = buildOrderFinancialInfo(baseData, orderBase);
            orderFinancialInfos.add(orderFinancialInfo);
        }

        saveBatch(orderBases);
        tradeService.saveBatch(orderTrades);
        financialInfoService.saveBatch(orderFinancialInfos);

        List<BizDomesticOrderProduct> orderProducts = new ArrayList<>();

        // 通过产品ID获取品牌信息
        List<Long> pdIdList = productDatas.stream().map(BizDomesticProductImportVo::getPdId).distinct().toList();
        List<PdInfoSpuBrandVo> pdBrands = pdInfoSpuTwoService.queryPdBrandByPdIds(pdIdList);
        Map<Long, PdInfoSpuBrandVo> pdBrandMap = pdBrands.stream().collect(Collectors.toMap(PdInfoSpuBrandVo::getPdId, Function.identity(), (k1, k2) -> k1));

        for (BizDomesticProductImportVo productData : productDatas) {
            BizDomesticOrderProduct orderProduct = buildProduct(productData);

            if (pdBrandMap.containsKey(orderProduct.getPdId())) {
                PdInfoSpuBrandVo pdBrand = pdBrandMap.getOrDefault(orderProduct.getPdId(), new PdInfoSpuBrandVo());
                orderProduct.setBrandId(pdBrand.getBrandId());
                orderProduct.setBrandNameCn(pdBrand.getBrandNameCn());
                orderProduct.setBrandNameEn(pdBrand.getBrandNameEn());
            }

            orderProducts.add(orderProduct);
        }

        domesticOrderProductService.saveBatch(orderProducts);
        // todo 生成产品快照信息

        List<BizCost> costs = new ArrayList<>();
        for (BizDomesticCostImportVo costData : costDatas) {
            BizCost cost = buildCost(costData);
            costs.add(cost);
        }
        bizCostService.saveBatch(costs);
        Map<Long, List<BizDomesticTransPlanImportVo>> transMap = transPlanDatas.stream().collect(Collectors.groupingBy(BizDomesticTransPlanImportVo::getOrderId));
        List<BizOrderTransPlan> transPlans = new ArrayList<>();
        List<BizOrderTransPlanCard> transPlanCards = new ArrayList<>();
        for (Map.Entry<Long, List<BizDomesticTransPlanImportVo>> entry : transMap.entrySet()) {
            List<BizDomesticTransPlanImportVo> transPlanList = entry.getValue();
            if (CollUtil.isNotEmpty(transPlanList)) {
                BizOrderTransPlanCard card = new BizOrderTransPlanCard();
                card.setCardId(IdWorker.getId());
                card.setBillId(transPlanDatas.get(0).getOrderId());
                card.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                card.setUpdateTime(new Date());
                card.setOrgId(user.getOrgId());
                card.setTenantId(user.getTenantId());
                transPlanCards.add(card);
                for (BizDomesticTransPlanImportVo transPlanData : transPlanList) {
                    BizOrderTransPlan transPlan = buildTransPlan(transPlanData, user);
                    transPlan.setCardId(card.getCardId());
                    transPlans.add(transPlan);
                }
            }
        }
        if (CollUtil.isNotEmpty(transPlanCards)) {
            transPlanCardService.saveBatch(transPlanCards);
        }
        if (CollUtil.isNotEmpty(transPlans)) {
            bizOrderTransPlanService.saveBatch(transPlans);
        }
    }

    @NotNull
    private static BizCost buildCost(BizDomesticCostImportVo costData) {
        BizCost cost = new BizCost();
        cost.setBillId(costData.getOrderId());
        cost.setBillType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        cost.setCostId(costData.getCostId());
        cost.setCostName(costData.getCostName());
        cost.setPaymentMethodId(costData.getPaymentMethodId());
        cost.setPaymentMethodName(costData.getPaymentMethodName());
        cost.setCollectionUnit(costData.getCollectionUnit());
        cost.setCostAmount(new BigDecimal(costData.getCostAmount()));
        cost.setRemarks(costData.getRemark());
        cost.setTenantId(SecurityUtil.getUser().getTenantId());
        return cost;
    }

    @NotNull
    private static BizDomesticOrderProduct buildProduct(BizDomesticProductImportVo productData) {
        BizDomesticOrderProduct orderProduct = new BizDomesticOrderProduct();
        orderProduct.setOrderId(productData.getOrderId());
        orderProduct.setPdId(productData.getPdId());
        orderProduct.setPdCode(productData.getPdCode());
        orderProduct.setPdCnName(productData.getPdCnName());
        orderProduct.setPdEnName(productData.getPdEnName());
        orderProduct.setPdCnModel(productData.getPdCnModel());
        orderProduct.setPdEnModel(productData.getPdEnModel());
        orderProduct.setSpecsCnName(productData.getSpecsCnName());
        orderProduct.setSpecsEnName(productData.getSpecsEnName());
        orderProduct.setUnitPrice(new BigDecimal(productData.getUnitPrice()));
        orderProduct.setCount(new BigDecimal(productData.getCount()));
        orderProduct.setMeterUnitName(productData.getMeterUnitName());
        orderProduct.setOrderAmount(new BigDecimal(productData.getOrderAmount()));
        orderProduct.setOverShortRatio(productData.getOverShortRatio());
        orderProduct.setAvailableStock(productData.getAvailableStock());
        orderProduct.setStockUp(productData.getStockUp());
        orderProduct.setRemark(productData.getRemark());
        orderProduct.setTenantId(SecurityUtil.getUser().getTenantId());
        return orderProduct;
    }

    @NotNull
    private static BizDomesticOrderFinancialInfo buildOrderFinancialInfo(BizDomesticBaseImportVo baseData, BizDomesticOrderBase orderBase) {
        BizDomesticOrderFinancialInfo orderFinancialInfo = new BizDomesticOrderFinancialInfo();
        orderFinancialInfo.setOrderId(orderBase.getOrderId());
        orderFinancialInfo.setIsInvoice(baseData.getIsInvoice());
        orderFinancialInfo.setIsTax(baseData.getIsTax());
        orderFinancialInfo.setCollectionAccountId(baseData.getCollectionAccountId());
        orderFinancialInfo.setCollectionAccountName(baseData.getCollectionAccountName());
        orderFinancialInfo.setAccountName(baseData.getAccountName());
        orderFinancialInfo.setBankName(baseData.getBankName());
        orderFinancialInfo.setBankAccount(baseData.getBankAccount());
        orderFinancialInfo.setBankAddress(baseData.getBankAddress());
        orderFinancialInfo.setTenantId(SecurityUtil.getUser().getTenantId());
        return orderFinancialInfo;
    }

    @NotNull
    private static BizDomesticOrderTrade buildOrderTrade(BizDomesticBaseImportVo baseData, BizDomesticOrderBase orderBase) {
        BizDomesticOrderTrade orderTrade = new BizDomesticOrderTrade();
        orderTrade.setOrderId(orderBase.getOrderId());
        orderTrade.setClauseId(baseData.getClauseId());
        orderTrade.setClauseName(baseData.getClauseName());
        orderTrade.setClauseContent(baseData.getClauseContent());
        orderTrade.setReplenishClauseContent(baseData.getReplenishClauseContent());
        orderTrade.setTenantId(SecurityUtil.getUser().getTenantId());
        return orderTrade;
    }

    @NotNull
    private BizDomesticOrderBase buildOrderBase(BizDomesticBaseImportVo baseData, SecurityUserInfo user) {
        BizDomesticOrderBase orderBase = new BizDomesticOrderBase();
        orderBase.setOrderId(ObjectUtil.isNull(baseData.getOrderId()) ? IdWorker.getId() : baseData.getOrderId());

        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.DOMESTIC_ORDERS, BizSourceBillTypeEnum.DOMESTIC_ORDER, orderBase.getOrderId(),
                baseData.getOrderCode(), user.getOrgId(), user.getTenantId());
        orderBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));

        orderBase.setOrderDate(baseData.getOrderTime());
        orderBase.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
        orderBase.setSaleType(baseData.getSaleType());
        orderBase.setCustomerId(baseData.getCustomerId());
        orderBase.setCustomerCode(baseData.getCustomerCode());
        orderBase.setCustomerName(baseData.getCustomerName());
        orderBase.setCustomerCountryName(null);
        orderBase.setCustomerCity(null);
        orderBase.setCustomerUserId(baseData.getCustomerUserId());
        orderBase.setCustomerUser(baseData.getCustomerUser());
        orderBase.setCustomerNumber(baseData.getCustomerNumber());
        orderBase.setCustomerOrderNumber(baseData.getCustomerOrderNumber());
        orderBase.setValidityPeriod(baseData.getValidityPeriod());
        orderBase.setSaleCompanyId(baseData.getSaleCompanyId());
        orderBase.setSaleCompany(baseData.getSaleCompany());
        orderBase.setSaleDepartmentId(baseData.getSaleDepartmentId());
        orderBase.setSaleDepartment(baseData.getSaleDepartment());
        orderBase.setPreparedBy(baseData.getPreparedBy());
        orderBase.setPreparedName(baseData.getPreparedName());
        orderBase.setRemark(baseData.getRemark());
        orderBase.setOrderId(user.getOrgId());
        orderBase.setTenantId(user.getTenantId());
        return orderBase;
    }

    private static void checkCollectionTerm(List<BizDomesticBaseImportVo> baseDatas) {
        List<String> collectionTermList = CollUtil.newArrayList("按订单收款", "按照指定日期", "按照账期收款");
        List<String> collectionTermStrs = baseDatas.stream().map(BizDomesticBaseImportVo::getCollectionTermStr)
                .filter(CharSequenceUtil::isNotBlank).toList();
        Collection<String> nonexistentCollectionTerm = CollUtil.subtract(collectionTermStrs, collectionTermList);
        if (CollUtil.isNotEmpty(nonexistentCollectionTerm)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentCollectionTerm);
            throw new ServiceException(BusinessCenterErrorCode.E39512, errorNameStr);
        }
    }

    private BaseResult<Object> validTransPlanDataAvailability(List<BizDomesticTransPlanImportVo> transPlanDatas,
                                                              List<BizDomesticBaseImportVo> baseDatas) {
        StringBuilder msg = new StringBuilder();
        //单据编号校验(必须为系统中存在的 || 本次导入的基础数据中存在的)
        List<String> codes = transPlanDatas.stream().map(BizDomesticTransPlanImportVo::getOrderCode).distinct().toList();
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderCode, codes)
                .eq(BizDomesticOrderBase::getOrgId, user.getOrgId()));
        List<String> databaseCodes = orderBases.stream().map(BizDomesticOrderBase::getOrderCode).collect(Collectors.toList());
        List<String> importingCodes = baseDatas.stream().map(BizDomesticBaseImportVo::getOrderCode)
                .filter(StrUtil::isNotBlank).toList();
        databaseCodes.addAll(importingCodes);
        if (codes.size() != databaseCodes.size()) {
            Collection<String> nonexistentOrderCodes = CollUtil.subtract(codes, databaseCodes);
            String errorNameStr = CharSequenceUtil.join(",", nonexistentOrderCodes);
            msg.append("存在未识别的单据编号:").append(errorNameStr);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THERE_IS_UNRECOGNIZED_DOCUMENT_NUMBER, errorNameStr);
        }

        //承运商
        List<String> carrierNames = transPlanDatas.stream().map(BizDomesticTransPlanImportVo::getCarrierName)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        if (CollUtil.isNotEmpty(carrierNames)) {
            List<BpCarrierArchivesBase> archivesBases = carrierArchivesService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BpCarrierArchivesBase>()
                            .in(BpCarrierArchivesBase::getCarrierName, carrierNames)
                            .eq(BpCarrierArchivesBase::getOrgId, user.getOrgId()));
            if (CollUtil.isNotEmpty(archivesBases)) {
                List<String> databaseCarrierNames = archivesBases.stream().map(BpCarrierArchivesBase::getCarrierName).toList();
                Collection<String> nonexistentCarrierNames = CollUtil.subtract(carrierNames, databaseCarrierNames);
                String errorNameStr = CharSequenceUtil.join(",", nonexistentCarrierNames);
                msg.append("存在未识别的承运商:").append(errorNameStr);
                return BaseResult.ofFailWithArgs(CommonErrorCode.THERE_IS_AN_UNRECOGNIZED_CARRIER, errorNameStr);
            } else {
                String errorNameStr = CharSequenceUtil.join(",", carrierNames);
                msg.append("存在未识别的承运商:").append(errorNameStr);
                return BaseResult.ofFailWithArgs(CommonErrorCode.THERE_IS_AN_UNRECOGNIZED_CARRIER, errorNameStr);
            }
        }

        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> validCostDataAvailability(List<BizDomesticCostImportVo> costDatas,
                                                         List<BizDomesticBaseImportVo> baseDatas) {
        StringBuilder msg = new StringBuilder();
        //单据编号校验(必须为系统中存在的 || 本次导入的基础数据中存在的)
        List<String> codes = costDatas.stream().map(BizDomesticCostImportVo::getOrderCode).distinct().toList();

        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderCode, codes)
                .eq(BizDomesticOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));
        List<String> databaseCodes = orderBases.stream().map(BizDomesticOrderBase::getOrderCode).collect(Collectors.toList());
        List<String> importingCodes = baseDatas.stream().map(BizDomesticBaseImportVo::getOrderCode)
                .filter(StrUtil::isNotBlank).toList();
        databaseCodes.addAll(importingCodes);

        if (codes.size() != databaseCodes.size()) {
            Collection<String> nonexistentOrderCodes = CollUtil.subtract(codes, databaseCodes);
            String errorNameStr = CharSequenceUtil.join(",", nonexistentOrderCodes);
            msg.append("存在未识别的单据编号:").append(errorNameStr);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THERE_IS_UNRECOGNIZED_DOCUMENT_NUMBER, errorNameStr);
        }
        Map<String, Long> databaseOrderMap = orderBases.stream()
                .collect(Collectors.toMap(BizDomesticOrderBase::getOrderCode, BizDomesticOrderBase::getOrderId));
        Map<String, Long> importingOrderMap = baseDatas.stream()
                .collect(Collectors.toMap(BizDomesticBaseImportVo::getOrderCode, BizDomesticBaseImportVo::getOrderId));
        databaseOrderMap.putAll(importingOrderMap);

        //费用名称
        List<String> costNames = costDatas.stream().map(BizDomesticCostImportVo::getCostName)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        Map<String, Long> costMap = new HashMap<>();
        if (CollUtil.isNotEmpty(costNames)) {
            SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
            sysBaseDataReqVo.setBaseDataType("ExpenseItem");
            sysBaseDataReqVo.setStatus(0);
            BaseResult<List<SysBaseDataPageVo>> costList = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
            List<SysBaseDataPageVo> data = costList.getData();
            if (CollUtil.isNotEmpty(data)) {
                List<String> existentCost = data.stream().map(SysBaseDataPageVo::getCnName).toList();
                Collection<String> nonexistentCost = CollUtil.subtract(costNames, existentCost);
                if (CollUtil.isNotEmpty(nonexistentCost)) {
                    String errorNameStr = CharSequenceUtil.join(",", nonexistentCost);
                    msg.append("以下费用名称暂不支持：").append(errorNameStr);
                    return BaseResult.ofFailWithArgs(CommonErrorCode.EXPENSE_NAME_IS_NOT_SUPPORTED_TEMPORARILY, errorNameStr);
                }
                costMap = data.stream()
                        .collect(Collectors.toMap(SysBaseDataPageVo::getCnName, SysBaseDataPageVo::getBaseDataId));
            }
        }

        //结算方式
        List<String> paymentMethodNames = costDatas.stream().map(BizDomesticCostImportVo::getPaymentMethodName)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        Map<String, Long> paymentMethodMap = new HashMap<>();
        if (CollUtil.isNotEmpty(paymentMethodNames)) {
            SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
            sysBaseDataReqVo.setBaseDataType("ClearingForm");
            sysBaseDataReqVo.setStatus(0);
            BaseResult<List<SysBaseDataPageVo>> paymentMethodList = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
            List<SysBaseDataPageVo> data = paymentMethodList.getData();
            if (CollUtil.isNotEmpty(data)) {
                List<String> existentCost = data.stream().map(SysBaseDataPageVo::getCnName).toList();
                Collection<String> nonexistentCost = CollUtil.subtract(costNames, existentCost);
                if (CollUtil.isNotEmpty(nonexistentCost)) {
                    String errorNameStr = CharSequenceUtil.join(",", nonexistentCost);
                    msg.append("以下付费方式暂不支持：").append(errorNameStr);
                    return BaseResult.ofFailWithArgs(CommonErrorCode.PAYMENT_METHOD_IS_NOT_SUPPORTED_TEMPORARILY, errorNameStr);
                }
                paymentMethodMap = data.stream()
                        .collect(Collectors.toMap(SysBaseDataPageVo::getCnName, SysBaseDataPageVo::getBaseDataId));
            }
        }

        for (BizDomesticCostImportVo costData : costDatas) {
            if (databaseOrderMap.containsKey(costData.getOrderCode())) {
                costData.setOrderId(databaseOrderMap.get(costData.getOrderCode()));
            } else {
                long orderId = IdWorker.getId();
                costData.setOrderId(orderId);
                for (BizDomesticBaseImportVo baseDatum : baseDatas) {
                    if (baseDatum.getOrderCode().equals(costData.getOrderCode())) {
                        baseDatum.setOrderId(orderId);
                    }
                }
            }
            costData.setCostId(costMap.get(costData.getCostName()));
            costData.setPaymentMethodId(paymentMethodMap.get(costData.getPaymentMethodName()));
        }

        return BaseResult.ofSuccess();
    }

    private static void fillProductFields(List<BizDomesticProductImportVo> productsData,
                                          List<BizDomesticBaseImportVo> baseDatas,
                                          Map<String, Long> databaseOrderMap,
                                          Map<String, PdInfoSpu> databasePdMap,
                                          Map<String, Integer> stockUpMap) {
        for (BizDomesticProductImportVo productsDatum : productsData) {
            if (databaseOrderMap.containsKey(productsDatum.getOrderCode())) {
                productsDatum.setOrderId(databaseOrderMap.get(productsDatum.getOrderCode()));
            } else {
                long orderId = IdWorker.getId();
                productsDatum.setOrderId(orderId);
                for (BizDomesticBaseImportVo baseDatum : baseDatas) {
                    if (baseDatum.getOrderCode().equals(productsDatum.getOrderCode())) {
                        baseDatum.setOrderId(orderId);
                    }
                }
            }
            //产品信息完善
            if (databasePdMap.containsKey(productsDatum.getPdCode())) {
                PdInfoSpu pdInfoSpu = databasePdMap.get(productsDatum.getPdCode());
                productsDatum.setPdId(pdInfoSpu.getPdId());
                productsDatum.setPdEnName(pdInfoSpu.getPdEnName());
                productsDatum.setPdEnModel(pdInfoSpu.getPdEnModel());
                productsDatum.setSpecsEnName(pdInfoSpu.getSpecsEnName());
            }
//            productsDatum.setCurrencyTypeId(currencyTypeMap.get(productsDatum.getCurrencyType()));
            productsDatum.setStockUp(stockUpMap.get(productsDatum.getStockUpStr()));
        }
    }

    private static void checkTaxAndInvoice(List<BizDomesticBaseImportVo> baseDatas) {
        List<String> strings = CollUtil.newArrayList("是", "否");
        List<String> invoices = baseDatas.stream().map(BizDomesticBaseImportVo::getInvoiceStr)
                .filter(CharSequenceUtil::isNotBlank).toList();
        Collection<String> nonexistentInvoices = CollUtil.subtract(invoices, strings);
        if (CollUtil.isNotEmpty(nonexistentInvoices)) {
            throw new ServiceException(BusinessCenterErrorCode.E39513);
        }
        List<String> tax = baseDatas.stream().map(BizDomesticBaseImportVo::getTaxStr)
                .filter(CharSequenceUtil::isNotBlank).toList();
        Collection<String> nonexistentTax = CollUtil.subtract(tax, strings);
        if (CollUtil.isNotEmpty(nonexistentTax)) {
            throw new ServiceException(BusinessCenterErrorCode.E39514);
        }
    }

    private static void checkSaleType(List<BizDomesticBaseImportVo> baseDatas) {
        BizOrderSaleTypeEnum[] values = BizOrderSaleTypeEnum.values();
        List<String> saleTypeMap = Arrays.stream(values).map(BizOrderSaleTypeEnum::getDesc).toList();
        List<String> errorSaleType = new ArrayList<>();
        for (BizDomesticBaseImportVo baseData : baseDatas) {
            if (saleTypeMap.contains(baseData.getSaleTypeStr())) {
                baseData.setSaleType(BizOrderSaleTypeEnum.getValueByDesc(baseData.getSaleTypeStr()));
            } else {
                errorSaleType.add(baseData.getSaleTypeStr());
            }
        }
        if (CollUtil.isNotEmpty(errorSaleType)) {
            String errorNameStr = CharSequenceUtil.join(",", errorSaleType);
            throw new ServiceException(BusinessCenterErrorCode.E39508, errorNameStr);
        }
    }

    @Nullable
    private BaseResult<Object> checkFromDatabase(List<BizDomesticBaseImportVo> baseDatas,
                                                 List<BizDomesticProductImportVo> productDatas,
                                                 List<BizDomesticCostImportVo> costDatas,
                                                 List<BizDomesticTransPlanImportVo> transPlanDatas) {
        //校验基本信息
        validBaseDataAvailability(baseDatas);

        //校验产品信息
        validProductDataAvailability(productDatas, baseDatas);

        //校验费用信息
        validCostDataAvailability(costDatas, baseDatas);

        //校验运输方案
        validTransPlanDataAvailability(transPlanDatas, baseDatas);

        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> validProductDataAvailability(List<BizDomesticProductImportVo> productsData,
                                                            List<BizDomesticBaseImportVo> baseDatas) {
        //单据编号校验(必须为系统中存在的 || 本次导入的基础数据中存在的)
        List<String> codes = productsData.stream().map(BizDomesticProductImportVo::getOrderCode).distinct().toList();
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BizDomesticOrderBase> orderBases = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .in(BizDomesticOrderBase::getOrderCode, codes)
                .eq(BizDomesticOrderBase::getOrgId, user.getOrgId()));
        List<String> databaseCodes = orderBases.stream().map(BizDomesticOrderBase::getOrderCode).collect(Collectors.toList());
        List<String> importingCodes = baseDatas.stream().map(BizDomesticBaseImportVo::getOrderCode)
                .filter(StrUtil::isNotBlank).toList();
        databaseCodes.addAll(importingCodes);

        if (codes.size() != databaseCodes.size()) {
            Collection<String> nonexistentOrderCodes = CollUtil.subtract(codes, databaseCodes);
            String errorNameStr = CharSequenceUtil.join(",", nonexistentOrderCodes);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.THERE_IS_UNRECOGNIZED_DOCUMENT_NUMBER, errorNameStr);
        }
        Map<String, Long> databaseOrderMap = orderBases.stream()
                .collect(Collectors.toMap(BizDomesticOrderBase::getOrderCode, BizDomesticOrderBase::getOrderId));


        //产品信息校验
        List<String> pdCodes = productsData.stream().map(BizDomesticProductImportVo::getPdCode).distinct().toList();
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.getBaseMapper().selectList(new LambdaQueryWrapper<PdInfoSpu>()
                .in(PdInfoSpu::getPdCode, pdCodes)
                .eq(PdInfoSpu::getOrgId, user.getOrgId()));
        List<String> databasePdCodes = pdInfoSpus.stream().map(PdInfoSpu::getPdCode).toList();
        if (pdCodes.size() != databasePdCodes.size()) {
            Collection<String> nonexistentPdCodes = CollUtil.subtract(pdCodes, databasePdCodes);
            String errorNameStr = CharSequenceUtil.join(",", nonexistentPdCodes);
            return BaseResult.ofFailWithArgs(CommonErrorCode.THERE_IS_AN_UNRECOGNIZED_PRODUCT_NUMBER, errorNameStr);
        }
        Map<String, PdInfoSpu> databasePdMap = pdInfoSpus.stream()
                .collect(Collectors.toMap(PdInfoSpu::getPdCode, p -> p));

        //产品名称/型号/规格校验
        List<String> pdNameError = new ArrayList<>();
        List<String> pdModelError = new ArrayList<>();
        List<String> pdSpecsError = new ArrayList<>();
        for (BizDomesticProductImportVo productsDatum : productsData) {
            if (databasePdMap.containsKey(productsDatum.getPdCode())) {
                PdInfoSpu pdInfoSpu = databasePdMap.get(productsDatum.getPdCode());
                if (!productsDatum.getPdCnName().equals(pdInfoSpu.getPdCnName())) {
                    pdNameError.add(pdInfoSpu.getPdCode());
                }
                if (!productsDatum.getPdCnModel().equals(pdInfoSpu.getPdCnModel())) {
                    pdModelError.add(pdInfoSpu.getPdCode());
                }
                if (!productsDatum.getSpecsCnName().equals(pdInfoSpu.getSpecsCnName())) {
                    pdSpecsError.add(pdInfoSpu.getPdCode());
                }
            }
        }
        if (CollUtil.isNotEmpty(pdNameError)) {
            String errorNameStr = CharSequenceUtil.join(",", pdNameError);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39503, errorNameStr);
        }

        if (CollUtil.isNotEmpty(pdModelError)) {
            String errorModelStr = CharSequenceUtil.join(",", pdModelError);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39504, errorModelStr);
        }

        if (CollUtil.isNotEmpty(pdSpecsError)) {
            String errorSpecsStr = CharSequenceUtil.join(",", pdSpecsError);
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.E39505, errorSpecsStr);
        }
        //备货方式
        List<String> stockUpNames = productsData.stream().map(BizDomesticProductImportVo::getStockUpStr)
                .filter(StrUtil::isNotBlank).distinct().toList();
        Map<String, Integer> stockUpMap = new HashMap<>();
        if (CollUtil.isNotEmpty(stockUpNames)) {
            BizPdStockUpEnum[] values = BizPdStockUpEnum.values();
            List<String> existentStockUpNames = Arrays.stream(values).map(BizPdStockUpEnum::getStockUpName).toList();
            Collection<String> nonexistentStockUpNames = CollUtil.subtract(stockUpNames, existentStockUpNames);
            if (CollUtil.isNotEmpty(nonexistentStockUpNames)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentStockUpNames);
                return BaseResult.ofFailWithArgs(CommonErrorCode.STOCK_PREPARATION_METHOD_DOES_NOT_EXIST, errorNameStr);
            }
            stockUpMap = Arrays.stream(values).collect(Collectors.toMap(BizPdStockUpEnum::getStockUpName,
                    BizPdStockUpEnum::getStockUp, (oldValue, newValue) -> oldValue));
        }

        fillProductFields(productsData, baseDatas, databaseOrderMap, databasePdMap, stockUpMap);

        return BaseResult.ofSuccess();
    }

    private void validBaseDataAvailability(List<BizDomesticBaseImportVo> baseDatas) {
        //单据编号重复校验
        orderCodeValid(baseDatas);
        SecurityUserInfo user = SecurityUtil.getUser();

        //销售类型
        checkSaleType(baseDatas);

        //客户编码及联系人
        Map<String, CrmCustomerBase> customerMap = validateAndBuildCustomerMap(baseDatas, user);

        //销售公司
        checkCompanyInfo(baseDatas, user);


        //销售部门
        Map<String, SysDept> deptMap = validateAndBuildDeptMap(baseDatas, user);

        //制单人
        Map<String, SysUser> userMap = validateAndBuildCreateUserMap(baseDatas, user);

        //订单条款
        List<String> clauseCodes = baseDatas.stream().map(BizDomesticBaseImportVo::getClauseCode)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        Map<String, SysOrderClause> clauseMap = vaildateAndBuildClauseMap(clauseCodes, user);

        //条款内容
        List<String> clauseContents = validClauseContents(baseDatas, clauseMap);
        if (CollUtil.isNotEmpty(clauseContents)) {
            String errorNameStr = CharSequenceUtil.join(",", clauseContents);
            throw new ServiceException(BusinessCenterErrorCode.E39516, errorNameStr);
        }

        //结算方式
        Map<String, Long> settlementMethodMap = validAndBuildSettlementMap(baseDatas, clauseCodes);

        //是否开票，是否含税
        checkTaxAndInvoice(baseDatas);


        //收款条件
        checkCollectionTerm(baseDatas);

        fillSomeFields(baseDatas, customerMap, deptMap, userMap, clauseMap, settlementMethodMap);
    }

    @NotNull
    private Map<String, Long> validAndBuildSettlementMap(List<BizDomesticBaseImportVo> baseDatas,
                                                         List<String> clauseCodes) {
        List<String> settlementMethodNames = baseDatas.stream().map(BizDomesticBaseImportVo::getSettlementMethodName)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        Map<String, Long> settlementMethodMap = new HashMap<>();
        if (CollUtil.isNotEmpty(settlementMethodNames)) {
            SysBaseDataReqVo sysBaseDataReqVo = new SysBaseDataReqVo();
            sysBaseDataReqVo.setBaseDataType("ClearingForm");
            sysBaseDataReqVo.setStatus(0);
            BaseResult<List<SysBaseDataPageVo>> baseDataList = sysBaseDataService.getBaseDataList(sysBaseDataReqVo);
            if (CollUtil.isNotEmpty(baseDataList.getData())) {
                List<String> names = baseDataList.getData().stream().map(SysBaseDataPageVo::getCnName).toList();
                Collection<String> nonexistentSettlementMethod = CollUtil.subtract(clauseCodes, names);
                if (CollUtil.isNotEmpty(nonexistentSettlementMethod)) {
                    String errorNameStr = CharSequenceUtil.join(",", nonexistentSettlementMethod);
                    throw new ServiceException(BusinessCenterErrorCode.E39517, errorNameStr);
                }
                settlementMethodMap = baseDataList.getData().stream().collect(Collectors.toMap(SysBaseDataPageVo::getCnName,
                        SysBaseDataPageVo::getBaseDataId, (oldValue, newValue) -> oldValue));
            } else {
                String errorNameStr = CharSequenceUtil.join(",", settlementMethodNames);
                throw new ServiceException(BusinessCenterErrorCode.E39517, errorNameStr);
            }

        }
        return settlementMethodMap;
    }

    @NotNull
    private Map<String, SysOrderClause> vaildateAndBuildClauseMap(List<String> clauseCodes,
                                                                  SecurityUserInfo user) {
        Map<String, SysOrderClause> clauseMap = new HashMap<>();
        if (CollUtil.isNotEmpty(clauseCodes)) {
            List<SysOrderClause> sysOrderClauses = orderClauseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<SysOrderClause>()
                            .in(SysOrderClause::getClauseCode, clauseCodes)
                            .eq(SysOrderClause::getClauseType, 0)
                            .eq(SysOrderClause::getOrgId, user.getOrgId()));
            List<String> existentClauseCodes = sysOrderClauses.stream().map(SysOrderClause::getClauseCode).toList();
            Collection<String> nonexistentClauseCodes = CollUtil.subtract(clauseCodes, existentClauseCodes);
            if (CollUtil.isNotEmpty(nonexistentClauseCodes)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentClauseCodes);
                throw new ServiceException(BusinessCenterErrorCode.E39518, errorNameStr);
            }
            clauseMap = sysOrderClauses.stream().collect(Collectors.toMap(SysOrderClause::getClauseCode, p -> p));
        }
        return clauseMap;
    }

    @NotNull
    private Map<String, SysUser> validateAndBuildCreateUserMap(List<BizDomesticBaseImportVo> baseDatas,
                                                               SecurityUserInfo user) {
        List<String> createUserCodes = baseDatas.stream()
                .map(BizDomesticBaseImportVo::getPreparedName).filter(StrUtil::isNotBlank).distinct().toList();
        Map<String, SysUser> userMap = new HashMap<>();
        if (CollUtil.isNotEmpty(createUserCodes)) {
            //获取当前操作人所属组织下的所有用户id
            List<Long> orgUserIds = userQueryService.getOrgUserIds(user.getOrgId());

            //获取当前组织下所有满足制单人名称的用户列表
            List<SysUser> sysUsers = userService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<SysUser>()
                            .in(SysUser::getUserCode, createUserCodes).in(SysUser::getUserId, orgUserIds));
            List<String> existentUserCodes = sysUsers.stream().map(SysUser::getUserCode).toList();
            Collection<String> nonexistentUserCodes = CollUtil.subtract(createUserCodes, existentUserCodes);
            if (CollUtil.isNotEmpty(nonexistentUserCodes)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentUserCodes);
                throw new ServiceException(BusinessCenterErrorCode.E39519, errorNameStr);
            }
            userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserCode, p -> p));
        }
        return userMap;
    }

    @NotNull
    private Map<String, SysDept> validateAndBuildDeptMap(List<BizDomesticBaseImportVo> baseDatas,
                                                         SecurityUserInfo user) {
        List<String> deptCodes = baseDatas.stream().map(BizDomesticBaseImportVo::getSaleDepartmentCode)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        Map<String, SysDept> deptMap = new HashMap<>();
        if (CollUtil.isNotEmpty(deptCodes)) {
            List<SysDept> sysDepts = deptService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<SysDept>()
                            .in(SysDept::getDeptCode, deptCodes)
                            .eq(SysDept::getOrgId, user.getOrgId()));
            List<String> existentDeptCodes = sysDepts.stream().map(SysDept::getDeptCode).toList();
            Collection<String> nonexistentDeptCodes = CollUtil.subtract(deptCodes, existentDeptCodes);
            if (CollUtil.isNotEmpty(nonexistentDeptCodes)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentDeptCodes);
                throw new ServiceException(BusinessCenterErrorCode.E39520, errorNameStr);
            }
            deptMap = sysDepts.stream().collect(Collectors.toMap(SysDept::getDeptCode, p -> p));
        }
        return deptMap;
    }

    private Map<String, CrmCustomerBase> validateAndBuildCustomerMap(List<BizDomesticBaseImportVo> baseDatas,
                                                                     SecurityUserInfo user) {
        List<String> customerCodes = baseDatas.stream()
                .map(BizDomesticBaseImportVo::getCustomerCode).distinct().toList();

        List<CrmCustomerBase> databaseCustomerInfos = customerBaseService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<CrmCustomerBase>()
                        .in(CrmCustomerBase::getCustomerCode, customerCodes)
                        .eq(CrmCustomerBase::getOrgId, user.getOrgId()));

        Map<String, CrmCustomerBase> customerMap = databaseCustomerInfos.stream()
                .collect(Collectors.toMap(CrmCustomerBase::getCustomerCode, p -> p));

        List<String> existentCustomerCodes = databaseCustomerInfos.stream().map(CrmCustomerBase::getCustomerCode).toList();
        Collection<String> nonexistentCustomerCodes = CollUtil.subtract(customerCodes, existentCustomerCodes);

        if (!nonexistentCustomerCodes.isEmpty()) {
            String errorNameStr = String.join(",", nonexistentCustomerCodes);
            throw new ServiceException(BusinessCenterErrorCode.E39509, errorNameStr);
        }

        //联系人
        List<Long> customerIds = databaseCustomerInfos.stream().map(CrmCustomerBase::getCustomerId).toList();
        validContact(baseDatas, customerIds);

        return customerMap;
    }

    private void checkCompanyInfo(List<BizDomesticBaseImportVo> baseDatas, SecurityUserInfo user) {
        List<String> companyNames = baseDatas.stream().map(BizDomesticBaseImportVo::getSaleCompany)
                .filter(CharSequenceUtil::isNotBlank).distinct().toList();
        if (CollUtil.isNotEmpty(companyNames)) {
            if (companyNames.size() > 1) {
                throw new ServiceException(BusinessCenterErrorCode.E39515);
            }
            SysOrganization org = organizationService.getById(user.getOrgId());
            if (!org.getOrgName().equals(companyNames.get(0))) {
                throw new ServiceException(BusinessCenterErrorCode.E39515);
            }
        }
    }

    private static void fillSomeFields(List<BizDomesticBaseImportVo> baseDatas,
                                       Map<String, CrmCustomerBase> customerMap,
                                       Map<String, SysDept> deptMap,
                                       Map<String, SysUser> userMap,
                                       Map<String, SysOrderClause> clauseMap,
                                       Map<String, Long> settlementMethodMap) {
        for (BizDomesticBaseImportVo baseData : baseDatas) {
            CrmCustomerBase customerBase = customerMap.get(baseData.getCustomerCode());
            baseData.setCustomerId(customerBase.getCustomerId());
            baseData.setCustomerName(customerBase.getCustomerName());

            SysDept sysDept = deptMap.get(baseData.getSaleDepartmentCode());
            if (ObjectUtil.isNotNull(sysDept)) {
                baseData.setSaleDepartmentId(sysDept.getDeptId());
                baseData.setSaleDepartment(sysDept.getDeptName());
            }
            SysUser sysUser = userMap.get(baseData.getPreparedName());
            if (ObjectUtil.isNotNull(sysUser)) {
                baseData.setPreparedBy(sysUser.getUserId());
            }
            SysOrderClause sysOrderClause = clauseMap.get(baseData.getClauseCode());
            if (ObjectUtil.isNotNull(sysOrderClause)) {
                baseData.setClauseId(sysOrderClause.getClauseId());
                baseData.setClauseName(sysOrderClause.getClauseName());
            }
            baseData.setSettlementMethodId(settlementMethodMap.get(baseData.getSettlementMethodName()));
            if (CharSequenceUtil.isNotEmpty(baseData.getInvoiceStr())) {
                if ("是".equals(baseData.getInvoiceStr())) {
                    baseData.setIsInvoice(Boolean.TRUE);
                } else {
                    baseData.setIsInvoice(Boolean.FALSE);
                }
            }
            if (CharSequenceUtil.isNotEmpty(baseData.getTaxStr())) {
                if ("是".equals(baseData.getTaxStr())) {
                    baseData.setIsTax(Boolean.TRUE);
                } else {
                    baseData.setIsTax(Boolean.FALSE);
                }
            }

            if (CharSequenceUtil.isNotEmpty(baseData.getCollectionTermStr())) {
                if (ObjectUtil.equals("按订单收款", (baseData.getTaxStr()))) {
                    baseData.setCollectionTerm(0);
                } else if (ObjectUtil.equals("指定日期收款", (baseData.getTaxStr()))) {
                    baseData.setCollectionTerm(1);
                } else if (ObjectUtil.equals("按照账期收款", (baseData.getTaxStr()))) {
                    baseData.setCollectionTerm(2);
                }
            }

        }
    }

    @NotNull
    private static List<String> validClauseContents(List<BizDomesticBaseImportVo> baseDatas,
                                                    Map<String, SysOrderClause> clauseMap) {
        List<String> clauseContents = new ArrayList<>();
        for (BizDomesticBaseImportVo baseData : baseDatas) {
            if (CharSequenceUtil.isNotBlank(baseData.getClauseContent())) {
                SysOrderClause sysOrderClause = clauseMap.get(baseData.getClauseCode());
                if (ObjectUtil.isNull(sysOrderClause)) {
                    clauseContents.add(baseData.getClauseContent());
                } else {
                    if (!baseData.getClauseContent().equals(sysOrderClause.getClauseContent())) {
                        clauseContents.add(baseData.getClauseContent());
                    }
                }
            }
        }
        return clauseContents;
    }

    private void validContact(List<BizDomesticBaseImportVo> baseDatas,
                              List<Long> customerIds) {
        List<SysContactVo> contactListByModuleIds = contactService.getContactAndFieldValueByModuleIds(customerIds);
        Map<Long, List<SysContactVo>> collect = contactListByModuleIds.stream()
                .collect(Collectors.groupingBy(SysContactVo::getModuleId));
        Map<String, Long> contactMap = contactListByModuleIds.stream()
                .collect(Collectors.toMap(SysContactVo::getContactName, SysContactVo::getContactId));
        List<String> errorContacts = new ArrayList<>();
        List<String> errorContactNumbers = new ArrayList<>();
        for (BizDomesticBaseImportVo baseData : baseDatas) {
            List<SysContactVo> sysContactVos = collect.get(baseData.getCustomerId());
            if (CharSequenceUtil.isNotBlank(baseData.getCustomerUser())) {
                if (CollUtil.isEmpty(sysContactVos)) {
                    errorContacts.add(baseData.getCustomerUser());
                } else {
                    List<String> customerUsers = sysContactVos.stream().map(SysContactVo::getContactName).toList();
                    if (customerUsers.contains(baseData.getCustomerUser())) {
                        baseData.setCustomerUserId(contactMap.get(baseData.getCustomerUser()));
                    } else {
                        errorContacts.add(baseData.getCustomerUser());
                    }
                }
            }

            if (CharSequenceUtil.isNotBlank(baseData.getCustomerNumber())) {
                if (CollUtil.isEmpty(sysContactVos)) {
                    errorContactNumbers.add(baseData.getCustomerNumber());
                } else {
                    Map<String, List<ContactTypeFiledValue>> userContactNumberMap = sysContactVos.stream()
                            .collect(Collectors.toMap(SysContactVo::getContactName, SysContactVo::getContactTypeList));
                    if (userContactNumberMap.containsKey(baseData.getCustomerUser())) {
                        List<ContactTypeFiledValue> userContacts = userContactNumberMap.get(baseData.getCustomerName());
                        for (ContactTypeFiledValue userContact : userContacts) {
                            if (!("PHONE".equals(userContact.getContactTypeCode())
                                    && baseData.getCustomerNumber().equals(userContact.getValue()))) {
                                errorContactNumbers.add(baseData.getCustomerNumber());
                            }
                        }
                    } else {
                        errorContactNumbers.add(baseData.getCustomerNumber());
                    }
                }
            }
        }
        if (!errorContacts.isEmpty()) {
            String errorNameStr = CharSequenceUtil.join(",", errorContacts);
            throw new ServiceException(BusinessCenterErrorCode.E39510, errorNameStr);
        }
        if (!errorContactNumbers.isEmpty()) {
            String errorNameStr = CharSequenceUtil.join(",", errorContactNumbers);
            throw new ServiceException(BusinessCenterErrorCode.E39511, errorNameStr);
        }
    }

    private void orderCodeValid(List<BizDomesticBaseImportVo> baseDatas) {
        List<String> orderCodes = baseDatas.stream().map(BizDomesticBaseImportVo::getOrderCode).toList();
        long count = orderCodes.stream().distinct().count();
        if (orderCodes.size() != count) {
            throw new ServiceException(BusinessCenterErrorCode.E39506);
        }
        List<BizDomesticOrderBase> dataBaseOrderCodes = baseMapper
                .selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                        .in(BizDomesticOrderBase::getOrderCode, orderCodes)
                        .eq(BizDomesticOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));
        if (CollUtil.isNotEmpty(dataBaseOrderCodes)) {
            List<String> existentOrderCodes = dataBaseOrderCodes.stream()
                    .map(BizDomesticOrderBase::getOrderCode).toList();
            String errorNameStr = CharSequenceUtil.join(",", existentOrderCodes);
            throw new ServiceException(BusinessCenterErrorCode.E39507, errorNameStr);
        }
    }

}
