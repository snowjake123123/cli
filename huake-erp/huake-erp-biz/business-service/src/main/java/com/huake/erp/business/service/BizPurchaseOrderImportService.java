package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizOrderBooleanEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.business.vo.req.BizPurchaseBaseImportVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderReqVo;
import com.huake.erp.business.vo.req.BizPurchaseProductImportVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsReceiptedInvoiceStatusEnum;
import com.huake.erp.model.base.constants.BaseDataTypeConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysGeographicalCountry;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysBaseDataReqVo;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysGeographicalCountryService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.time.DateUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购订单导入业务层
 *
 * @author kimi
 * @since 2023-10-12
 **/
@Service
@Slf4j
public class BizPurchaseOrderImportService {
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizPurchaseOrderFinanceService financeService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizPurchaseOrderProductService productService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private SysGeographicalCountryService countryService;
    @Resource
    private SysBaseDataService baseDataService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;

    /**
     * 采购订单导出
     *
     * @param orderSelVo 查询条件
     * @param response   响应方式
     */
    @SneakyThrows
    public void export(BizPurchaseOrderReqVo orderSelVo, HttpServletResponse response) {
        ExcelUtil.setMetaData(response);
        if (Objects.nonNull(orderSelVo.getEndTime())) {
            orderSelVo.setEndTime(DateUtils.addDays(orderSelVo.getEndTime(), NumberConstants.ONE));
        }
        orderSelVo.setOrgId(SecurityUtil.getUser().getOrgId());
        // 采购订单信息
        List<Long> purchaseOdIdList =
                purchaseOrderService.getBaseMapper().listPurchaseBySelVo(orderSelVo);

        org.springframework.core.io.Resource resource = new ClassPathResource("templates/purchaseOrderExportExcel.xlsx");
        ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                .withTemplate(resource.getInputStream())
                .excelType(ExcelTypeEnum.XLSX)
                .build();

        log.info("采购订单导出数据的条数：{}, 参数：{}", purchaseOdIdList.size(), JSON.toJSONString(orderSelVo));
        // 无订单信息 导出模板即可
        if (CollUtil.isEmpty(purchaseOdIdList)) {
            ExcelUtil.close(excelWriter, response);
            return;
        }

        // 采购订单基础信息
        List<BizPurchaseOrderBase> orderBaseList = purchaseOrderService.listByIds(purchaseOdIdList);
        // 订单排序
        orderBaseList.sort((o1, o2) -> {
            int index1 = purchaseOdIdList.indexOf(o1.getOrderId());
            int index2 = purchaseOdIdList.indexOf(o2.getOrderId());
            return (index1 == -1 || index2 == -1) ? (index2 - index1) : (index1 - index2);
        });

        // 采购订单产品信息
        List<BizPurchaseOrderProduct> productList = productService.findProductByOrderIds(purchaseOdIdList);
        int index = 0;
        List<BizPurchaseBaseImportVo> baseList = assembleImportBase(orderBaseList);
        ExcelUtil.writeSheet(excelWriter, index++, NumberConstants.ZERO, baseList);
        List<BizPurchaseProductImportVo> productImportList = assembleImportProduct(orderBaseList, productList);
        ExcelUtil.writeSheet(excelWriter, index, NumberConstants.ZERO, productImportList);

        ExcelUtil.close(excelWriter, response);
    }

    /**
     * 组装采购订单产品信息
     *
     * @param orderBaseList 采购订单基础信息
     * @param productList   采购订单产品信息
     * @return 需要输出的产品信息
     */
    private List<BizPurchaseProductImportVo> assembleImportProduct(List<BizPurchaseOrderBase> orderBaseList,
                                                                   List<BizPurchaseOrderProduct> productList) {
        List<BizPurchaseProductImportVo> result = Lists.newArrayList();

        Map<Long, List<BizPurchaseOrderProduct>> productMap =
                productList.stream().collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
        for (BizPurchaseOrderBase orderBase : orderBaseList) {
            List<BizPurchaseOrderProduct> products = productMap.get(orderBase.getOrderId());
            if (CollUtil.isEmpty(products)) {
                continue;
            }
            for (BizPurchaseOrderProduct product : products) {
                BizPurchaseProductImportVo importVo = new BizPurchaseProductImportVo();
                BeanUtil.copyProperties(product, importVo);
                importVo.setOrderCode(orderBase.getOrderCode());
                importVo.setCurrencyName(orderBase.getCurrencyName());
                importVo.setDeliveryCycleStr(String.valueOf(product.getDeliveryCycle()));
                result.add(importVo);
            }
        }
        return result;
    }

    /**
     * 组装订单基础信息
     *
     * @param orderBaseList 订单基础信息
     * @return 封装好的基础信息
     */
    private List<BizPurchaseBaseImportVo> assembleImportBase(List<BizPurchaseOrderBase> orderBaseList) {
        List<BizPurchaseBaseImportVo> result = Lists.newArrayListWithCapacity(orderBaseList.size());
        // 获取相关财务信息
        List<Long> ids = orderBaseList.stream()
                .map(BizPurchaseOrderBase::getOrderId).distinct().toList();
        List<BizPurchaseOrderFinance> finances = financeService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                        .in(BizPurchaseOrderFinance::getPurchaseId, ids));
        Map<Long, BizPurchaseOrderFinance> financeMap = finances.stream()
                .collect(Collectors.toMap(BizPurchaseOrderFinance::getPurchaseId, Function.identity()));
        //制单人id
        Set<Long> userIds = orderBaseList.stream()
                .map(BizPurchaseOrderBase::getCreateBy).collect(Collectors.toSet());
        //获取用户列表
        List<SysUser> sysUsers = userQueryService.getUserByIds(userIds);
        Map<Long, SysUser> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity()));
        for (BizPurchaseOrderBase orderBase : orderBaseList) {
            BizPurchaseBaseImportVo baseImportVo = new BizPurchaseBaseImportVo();
            BeanUtil.copyProperties(orderBase, baseImportVo);
            // 采购类型
            baseImportVo.setPurchaseTypeName(PurchaseTypeEnum.getDescByValue(orderBase.getPurchaseType()));
            //源单类型
            if (!Objects.equals(orderBase.getSaleOrderType(), BizSourceBillTypeEnum.NONE.getValue())) {
                baseImportVo.setSourceTypeName(BizSourceBillTypeEnum.getDescByValue(orderBase.getSaleOrderType()));
            }
            //制单人以及原制单人数据填充
            SysUser createUser = userMap.get(orderBase.getCreateBy());
            if (Objects.nonNull(createUser)) {
                baseImportVo.setCreateCode(createUser.getUserCode());
            }
            baseImportVo.setSourcePreparedCode(orderBase.getSourceOrderBy());
            BizPurchaseOrderFinance finance = financeMap.get(orderBase.getOrderId());
            if (Objects.nonNull(finance)) {
                baseImportVo.setIsTaxStr(BizOrderBooleanEnum.getDescByBoolVal(finance.getTax()));
            }
            // 单据时间格式转化
            if (Objects.nonNull(orderBase.getOrderDate())) {
                baseImportVo.setOrderDate(DateUtil.parse(DateUtil.format(orderBase.getOrderDate(), DatePattern.NORM_DATE_PATTERN), DatePattern.NORM_DATE_PATTERN));
            }
            result.add(baseImportVo);
        }

        return result;
    }

    /**
     * 采购订单导入
     *
     * @param file 接受文件
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    @SneakyThrows
    public BaseResult<Object> excelImport(MultipartFile file) {
        List<BizPurchaseBaseImportVo> baseList = EasyExcelFactory.read(file.getInputStream())
                .head(BizPurchaseBaseImportVo.class).sheet(0)
                .headRowNumber(NumberConstants.FOUR).doReadSync();
        List<BizPurchaseProductImportVo> productImportVoList = EasyExcelFactory.read(file.getInputStream())
                .head(BizPurchaseProductImportVo.class).sheet(1)
                .headRowNumber(NumberConstants.FOUR).doReadSync();
        Map<String, BizPurchaseBaseImportVo> importVoMap = baseList.stream()
                .collect(Collectors.toMap(BizPurchaseBaseImportVo::getOrderCode, Function.identity()));
        //  校验信息
        BaseResult<Object> baseResult = validParam(importVoMap, baseList, productImportVoList);
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        //封装基础信息
        List<BizPurchaseOrderBase> orderBases = buildBase(baseList);
        Map<String, BizPurchaseOrderBase> baseMap = orderBases.stream()
                .collect(Collectors.toMap(BizPurchaseOrderBase::getOrderCode, Function.identity()));
        // 封装产品数据
        List<BizPurchaseOrderProduct> orderProductList = buildProduct(baseMap, productImportVoList);
        if (CollUtil.isNotEmpty(orderBases)) {
            // 设置商品价格
            Map<Long, List<BizPurchaseOrderProduct>> productMap = orderProductList
                    .stream().collect(Collectors.groupingBy(BizPurchaseOrderProduct::getPurchaseId));
            // 设置总价格
            for (BizPurchaseOrderBase orderBase : orderBases) {
                BigDecimal productAmount = BigDecimal.ZERO;
                if (CollUtil.isNotEmpty(productMap)) {
                    productAmount = productMap.get(orderBase.getOrderId()).stream()
                            .map(BizPurchaseOrderProduct::getOrderPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
                }

                orderBase.setTotalProductAmount(productAmount);
                orderBase.setTotalOrderAmount(productAmount);
            }
            purchaseOrderService.saveBatch(orderBases);
            //封装财务信息
            financeService.saveBatch(CollUtil.trans(orderBases, o -> {
                BizPurchaseOrderFinance finance = new BizPurchaseOrderFinance();
                finance.setPurchaseId(o.getOrderId());
                finance.setTax(importVoMap.get(o.getOrderCode()).getIsTax());
                return finance;
            }));
        }

        if (CollUtil.isNotEmpty(orderProductList)) {
            productService.saveBatch(orderProductList);
        }
        return BaseResult.ofSuccess(orderBases.size());
    }

    private List<BizPurchaseOrderProduct> buildProduct(Map<String, BizPurchaseOrderBase> baseMap,
                                                       List<BizPurchaseProductImportVo> productImportVoList) {
        // 查询产品品牌
        List<Long> pdIds = productImportVoList.stream().map(BizPurchaseProductImportVo::getPdId).distinct().toList();
        List<PdInfoSpuBrandVo> pdInfoSpuBrandVos = pdInfoSpuTwoService.queryPdBrandByPdIds(pdIds);
        Map<Long, PdInfoSpuBrandVo> brandMap = new HashMap<>();
        if (CollUtil.isNotEmpty(pdInfoSpuBrandVos)) {
            brandMap = pdInfoSpuBrandVos.stream().collect(Collectors.toMap(PdInfoSpuBrandVo::getPdId, Function.identity()));
        }
        List<BizPurchaseOrderProduct> orderProductList = new ArrayList<>();
        for (BizPurchaseProductImportVo p : productImportVoList) {
            BizPurchaseOrderProduct product = new BizPurchaseOrderProduct();
            BeanUtil.copyProperties(p, product);
            BizPurchaseOrderBase orderBase = baseMap.get(p.getOrderCode());
            if (Objects.nonNull(orderBase)) {
                product.setPurchaseId(orderBase.getOrderId());
            } else {
                throw new ServiceException(BusinessCenterErrorCode.E39427);
            }
            // 处理产品品牌
            if (Objects.nonNull(product.getPdId()) && brandMap.containsKey(product.getPdId())) {
                PdInfoSpuBrandVo spuBrandVo = brandMap.get(product.getPdId());
                product.setBrandId(spuBrandVo.getBrandId());
                product.setBrandNameCn(spuBrandVo.getBrandNameCn());
                product.setBrandNameEn(spuBrandVo.getBrandNameEn());
            }
        }
        return orderProductList;
    }

    @NotNull
    private List<BizPurchaseOrderBase> buildBase(List<BizPurchaseBaseImportVo> baseList) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return CollUtil.trans(baseList, baseImportVo -> {
            Long orderId = IdWorker.getId();
            BizPurchaseOrderBase orderBase = new BizPurchaseOrderBase();
            BeanUtil.copyProperties(baseImportVo, orderBase);
            orderBase.setOrderId(orderId);
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PRODUCT_ARCHIVES, BizSourceBillTypeEnum.PRODUCT_ARCHIVES,
                    orderBase.getOrderId(), baseImportVo.getOrderCode(), orderBase.getOrgId(), orderBase.getTenantId());
            orderBase.setOrderCode(codeRuleBillService.getCodeAndValidRepeatSimple(paramVo));
            orderBase.setPurchaseType(PurchaseTypeEnum.getValueByDesc(baseImportVo.getPurchaseTypeName()));
            orderBase.setFlowState(PcsFlowStateEnum.EMPTY.getCode());
            orderBase.setOrderStatus(BizOrderStatusEnum.COMPLETED.getValue());
            orderBase.setEntryStatus(WmsEntryStatusEnum.IS_ENTRY.getEntryStatus());
            orderBase.setInvoiceStatus(FmsReceiptedInvoiceStatusEnum.RECEIPTED_INVOICE.getStatus());
            orderBase.setPaymentStatus(FmsPaymentStatusEnum.PAID.getVal());
            orderBase.setOrgId(user.getOrgId());
            orderBase.setSubBill(Boolean.FALSE);
            orderBase.setTenantId(user.getTenantId());
            orderBase.setCreateTime(new Date());
            orderBase.setUpdateTime(new Date());
            return orderBase;
        }).stream().toList();
    }

    private static void sourceTypeCheck(List<BizPurchaseBaseImportVo> baseList) {
        List<String> errorCodeList = new ArrayList<>();
        for (BizPurchaseBaseImportVo importVo : baseList) {
            //如果全为空，跳过校验
            if (Objects.isNull(importVo.getSourceTypeName())
                    && Objects.isNull(importVo.getSourceOrderCode())
                    && Objects.isNull(importVo.getSourcePreparedCode())) {
                importVo.setSourceType(BizSourceBillTypeEnum.NONE.getValue());
                continue;
            }
            //有一个为空就报错
            if (Objects.isNull(importVo.getSourceTypeName())
                    || Objects.isNull(importVo.getSourceOrderCode())
                    || Objects.isNull(importVo.getSourcePreparedCode())) {
                errorCodeList.add(importVo.getOrderCode());
            }
            //校验类型
            if (ObjectUtil.notEqual(importVo.getSourceTypeName(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc())
                    && ObjectUtil.notEqual(importVo.getSourceTypeName(), BizSourceBillTypeEnum.EXPORT_ORDER.getDesc())
                    && ObjectUtil.notEqual(importVo.getSourceTypeName(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getDesc())) {
                errorCodeList.add(importVo.getOrderCode());
            }
        }
        if (CollUtil.isNotEmpty(errorCodeList)) {
            throw new ServiceException(CommonErrorCode.THE_SALES_TYPE_IS_INCORRECT, errorCodeList);
        }
    }

    private BaseResult<Object> validParam(Map<String, BizPurchaseBaseImportVo> baseMap,
                                          List<BizPurchaseBaseImportVo> baseList,
                                          List<BizPurchaseProductImportVo> productImportVoList) {
        if (CollUtil.isEmpty(baseList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_NO_ORDER_ERROR);
        }
        // 数据为空校验
        String errorMessage = ValidatorUtil.validateListFast(baseList);
        if (StringUtils.isNotBlank(errorMessage)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.BIZ_PURCHASE_ORDER_IMPORT_ERROR, "采购订单信息中", errorMessage);
        }
        errorMessage = ValidatorUtil.validateListFast(productImportVoList);
        if (StringUtils.isNotBlank(errorMessage)) {
            return BaseResult.ofFailWithArgs(BusinessCenterErrorCode.BIZ_PURCHASE_ORDER_IMPORT_ERROR, "产品信息中", errorMessage);
        }
        //编码重复校验
        orderCodeValid(baseList);

        //是否含税校验
        baseList.forEach(b -> {
            if (Boolean.FALSE.equals(BizOrderBooleanEnum.checkDesc(b.getIsTaxStr()))) {
                throw new ServiceException(CommonErrorCode.TAX_INCLUSIVE_INFORMATION_IS_FILLED_IN_INCORRECTLY, b.getOrderCode());
            }
            b.setIsTax(BizOrderBooleanEnum.getBoolByDesc(b.getIsTaxStr()));
        });

        //源单类型校验
        sourceTypeCheck(baseList);
        //单据类型校验
        purchaseTypeCheck(baseList);
        //制单人
        List<String> createUserCodes = baseList.stream()
                .map(BizPurchaseBaseImportVo::getCreateCode).filter(StrUtil::isNotBlank).distinct().toList();
        List<Long> orgUserIds = userQueryService.getOrgUserIds(SecurityUtil.getUser().getOrgId());

        //获取当前组织下所有满足制单人名称的用户列表
        List<SysUser> sysUsers = userQueryService.getUserByIds(orgUserIds);
        Map<String, SysUser> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserCode, Function.identity()));
        for (BizPurchaseBaseImportVo importVo : baseList) {
            SysUser createUser = userMap.get(importVo.getCreateCode());
            if (Objects.isNull(createUser)) {
                throw new ServiceException(CommonErrorCode.CREATOR_FILE_DOES_NOT_EXIST, importVo.getCreateCode());
            }
        }

        List<String> errorSourcePreparedName = new ArrayList<>();
        //国家校验
        Map<String, SysGeographicalCountry> countryMap = checkCountry(baseList);
        //校验交易币别
        Map<String, SysBaseDataPageVo> currencyMap = checkCurrency(baseList);
        //产品信息校验
        checkPds(baseMap, productImportVoList);

        //源单为内销订单校验
        checkDomestic(baseList, userMap, errorSourcePreparedName);

        //源单为出口订单校验
        checkExport(baseList, userMap, errorSourcePreparedName);
        //源单为赠品订单校验
        checkGift(baseList, userMap, errorSourcePreparedName);

        if (CollUtil.isNotEmpty(errorSourcePreparedName)) {
            String errorNameStr = CharSequenceUtil.join(",", errorSourcePreparedName);
            throw new ServiceException(BusinessCenterErrorCode.E39534, errorNameStr);
        }
        //供货商编码
        Map<String, BpSupplierArchivesBase> supplierMap = checkSupplier(baseList);

        if (CollUtil.isNotEmpty(createUserCodes)) {
            //获取当前操作人所属组织下的所有用户id
            List<String> existentUserCodes = sysUsers.stream().map(SysUser::getUserCode).toList();
            Collection<String> nonexistentUserCodes = CollUtil.subtract(createUserCodes, existentUserCodes);
            if (CollUtil.isNotEmpty(nonexistentUserCodes)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentUserCodes);
                throw new ServiceException(BusinessCenterErrorCode.E39535, errorNameStr);
            }
        }

        for (BizPurchaseBaseImportVo importVo : baseList) {
            importVo.setSupplierId(supplierMap.get(importVo.getSupplierCode()).getSupplierId());
            if (CharSequenceUtil.isBlank(importVo.getSourceTypeName())) {
                importVo.setSourceType(BizSourceBillTypeEnum.NONE.getValue());
            }
            importVo.setSupplierName(supplierMap.get(importVo.getSupplierCode()).getSupplierName());
            importVo.setCreateBy(userMap.get(importVo.getCreateCode()).getUserId());
            importVo.setCreateName(userMap.get(importVo.getCreateCode()).getRealName());
            importVo.setCurrencyId(currencyMap.get(importVo.getCurrencyName()).getBaseDataId());
            importVo.setCountryId(countryMap.get(importVo.getCountryName()).getId());
        }
        return BaseResult.ofSuccess();
    }

    private void purchaseTypeCheck(List<BizPurchaseBaseImportVo> baseList) {
        List<String> purchaseTypeNames = baseList.stream()
                .map(BizPurchaseBaseImportVo::getPurchaseTypeName)
                .filter(Objects::nonNull)
                .toList();
        List<String> errorTypeList = new ArrayList<>();
        for (String purchaseTypeName : purchaseTypeNames) {
            if (Objects.equals(purchaseTypeName, PurchaseTypeEnum.MERGE.getDesc())) {
                throw new ServiceException(CommonErrorCode.IMPORT_IS_NOT_SUPPORTED_TEMPORARILY);
            }
            if (Boolean.FALSE.equals(PurchaseTypeEnum.checkDesc(purchaseTypeName))) {
                errorTypeList.add(purchaseTypeName);
            }
        }
        if (CollUtil.isNotEmpty(errorTypeList)) {
            String errorNameStr = CharSequenceUtil.join(",", errorTypeList);
            throw new ServiceException(CommonErrorCode.THERE_IS_AN_UNRECOGNIZED_PROCUREMENT_TYPE, errorNameStr);
        }
    }

    private Map<String, SysBaseDataPageVo> checkCurrency(List<BizPurchaseBaseImportVo> baseList) {
        Set<String> currencySet = baseList.stream().map(BizPurchaseBaseImportVo::getCurrencyName)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.toSet());
        Map<String, SysBaseDataPageVo> countryMap = MapUtil.newHashMap();
        if (CollUtil.isEmpty(currencySet)) {
            countryMap.put(null, null);
            return countryMap;
        }
        SysBaseDataReqVo reqVo = new SysBaseDataReqVo();
        reqVo.setTenantId(SecurityUtil.getUser().getTenantId());
        reqVo.setBaseDataType(BaseDataTypeConstants.CURRENCY);
        List<SysBaseDataPageVo> baseDatas = baseDataService.getBaseDataList(reqVo).getData();
        if (CollUtil.isEmpty(baseDatas)) {
            throw new ServiceException(BusinessCenterErrorCode.E39521, currencySet);
        }
        List<String> existentCurrencyNames = baseDatas.stream().map(SysBaseDataPageVo::getEnName).toList();
        Collection<String> nonexistentCurrencyNames = CollUtil.subtract(currencySet, existentCurrencyNames);
        if (CollUtil.isNotEmpty(nonexistentCurrencyNames)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentCurrencyNames);
            throw new ServiceException(BusinessCenterErrorCode.E39521, errorNameStr);
        }
        return baseDatas.stream()
                .collect(Collectors.toMap(SysBaseDataPageVo::getEnName, Function.identity(), (c1, c2) -> c1));
    }

    private Map<String, SysGeographicalCountry> checkCountry(List<BizPurchaseBaseImportVo> baseList) {
        Set<String> countrySet = baseList.stream().map(BizPurchaseBaseImportVo::getCountryName)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.toSet());
        Map<String, SysGeographicalCountry> countryMap = MapUtil.newHashMap();
        if (CollUtil.isEmpty(countrySet)) {
            countryMap.put(null, null);
            return MapUtil.newHashMap();
        }
        List<SysGeographicalCountry> countries = countryService.list(new LambdaQueryWrapper<SysGeographicalCountry>()
                .in(SysGeographicalCountry::getCname, countrySet));
        if (CollUtil.isEmpty(countries)) {
            throw new ServiceException(BusinessCenterErrorCode.E39522, countrySet);
        }
        List<String> existentCountryNames = countries.stream().map(SysGeographicalCountry::getCname).toList();
        Collection<String> nonexistentCountryNames = CollUtil.subtract(countrySet, existentCountryNames);
        if (CollUtil.isNotEmpty(nonexistentCountryNames)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentCountryNames);
            throw new ServiceException(BusinessCenterErrorCode.E39522, errorNameStr);
        }
        return countries.stream()
                .collect(Collectors.toMap(SysGeographicalCountry::getCname, Function.identity(), (c1, c2) -> c1));
    }

    private void checkPds(Map<String, BizPurchaseBaseImportVo> baseMap, List<BizPurchaseProductImportVo> productImportVoList) {
        Set<String> pdOrderCodes = productImportVoList.stream().map(BizPurchaseProductImportVo::getOrderCode).collect(Collectors.toSet());
        pdOrderCodes.forEach(o -> {
            if (!CollUtil.contains(baseMap.keySet(), o)) {
                throw new ServiceException(BusinessCenterErrorCode.E39523, o);
            }
        });


        //所有产品编码
        Set<String> pdCodes = productImportVoList.stream().map(BizPurchaseProductImportVo::getPdCode).collect(Collectors.toSet());
        //根据单据编号分组
        Map<String, List<BizPurchaseProductImportVo>> pdImportMap = productImportVoList.stream()
                .collect(Collectors.groupingBy(BizPurchaseProductImportVo::getOrderCode));
        //校验空编码以及同一单据的重复产品
        for (String order : baseMap.keySet()) {
            List<BizPurchaseProductImportVo> pds = pdImportMap.get(order);
            if (CollUtil.isEmpty(pds)) {
                throw new ServiceException(BusinessCenterErrorCode.E39524, order);
            }
            if (pds.stream().anyMatch(p -> Objects.isNull(p.getPdCode()))) {
                throw new ServiceException(BusinessCenterErrorCode.E39525, order);
            }
            if (pds.stream().anyMatch(p -> Objects.isNull(p.getSkuPdCode()))) {
                throw new ServiceException(BusinessCenterErrorCode.E39526, order);
            }
            Set<String> currentSetPdCodes = pds.stream().map(BizPurchaseProductImportVo::getPdCode).collect(Collectors.toSet());
            List<String> currentAllPdCodes = pds.stream().map(BizPurchaseProductImportVo::getPdCode).toList();
            Collection<String> repeatedPds = CollUtil.subtract(currentAllPdCodes, currentSetPdCodes);
            if (currentAllPdCodes.size() != currentSetPdCodes.size()) {
                String errorNameStr = CharSequenceUtil.join(",", repeatedPds);
                throw new ServiceException(BusinessCenterErrorCode.E39527, order, errorNameStr);
            }
            //校验交易币别是否和单据一致
            pds.forEach(p -> {
                if (ObjectUtil.notEqual(p.getCurrencyName(), baseMap.get(order).getCurrencyName())) {
                    throw new ServiceException(BusinessCenterErrorCode.E39528, order, p.getPdCode());
                }
            });
        }
        //校验金额有误产品
        productImportVoList.forEach(p -> {
            if (p.getOrderPrice().compareTo(p.getUnitPrice()
                    .multiply(p.getPurchaseNum()).setScale(NumberConstants.TWO, RoundingMode.HALF_UP)) != 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39529, p.getOrderCode(), p.getPdCode());
            }
        });
        //校验不存在产品
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.list(new LambdaQueryWrapper<PdInfoSpu>()
                .in(PdInfoSpu::getPdCode, pdCodes)
                .eq(PdInfoSpu::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(PdInfoSpu::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .ne(PdInfoSpu::getPdType, ProductTypeEnum.RECYCLE_BIN.getType()));
        List<String> existentPdCodes = pdInfoSpus.stream().map(PdInfoSpu::getPdCode).toList();
        Collection<String> nonexistentPdCodes = CollUtil.subtract(pdCodes, existentPdCodes);
        if (CollUtil.isNotEmpty(nonexistentPdCodes)) {
            String errorNameStr = CharSequenceUtil.join(",", nonexistentPdCodes);
            throw new ServiceException(BusinessCenterErrorCode.E39530, errorNameStr);
        }

        Map<String, PdInfoSpu> pdMap = pdInfoSpus.stream()
                .collect(Collectors.toMap(PdInfoSpu::getPdCode, Function.identity(), (p1, p2) -> p1));

        //填充数据
        productImportVoList.forEach(p -> {
            p.setPdId(pdMap.get(p.getPdCode()).getPdId());
            try {
                int deliveryCycle = Integer.parseInt(p.getDeliveryCycleStr());
                p.setDeliveryCycle(deliveryCycle);
            } catch (NumberFormatException e) {
                throw new ServiceException(BusinessCenterErrorCode.E39428, p.getOrderCode(), p.getPdCode());
            }
        });
    }

    private Map<String, BpSupplierArchivesBase> checkSupplier(List<BizPurchaseBaseImportVo> baseList) {
        List<String> supplierCodes = baseList.stream()
                .map(BizPurchaseBaseImportVo::getSupplierCode).filter(StrUtil::isNotBlank).toList();
        if (CollUtil.isNotEmpty(supplierCodes)) {
            List<BpSupplierArchivesBase> supplierArchivesBases = supplierArchivesService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                            .in(BpSupplierArchivesBase::getSupplierCode, supplierCodes)
                            .eq(BpSupplierArchivesBase::getOrgId, SecurityUtil.getUser().getOrgId()));
            List<String> existentSupplierCodes = supplierArchivesBases.stream().map(BpSupplierArchivesBase::getSupplierCode).toList();
            Collection<String> nonexistentSupplierCodes = CollUtil.subtract(supplierCodes, existentSupplierCodes);
            if (CollUtil.isNotEmpty(nonexistentSupplierCodes)) {
                String errorNameStr = CharSequenceUtil.join(",", nonexistentSupplierCodes);
                throw new ServiceException(BusinessCenterErrorCode.E39531, errorNameStr);
            }
            return supplierArchivesBases
                    .stream().collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierCode,
                            Function.identity()));
        }
        return MapUtil.newHashMap();
    }

    private void checkExport(List<BizPurchaseBaseImportVo> baseList,
                             Map<String, SysUser> userMap,
                             List<String> errorSourcePreparedName) {
        List<String> exportOrderCodes = baseList.stream()
                .filter(item -> ObjectUtil.equals(item.getSourceTypeName(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getDesc()))
                .map(BizPurchaseBaseImportVo::getSourceOrderCode).toList();
        if (CollUtil.isNotEmpty(exportOrderCodes)) {
            List<BizExportOrderBase> exportOrderBases = exportOrderBaseService.list(new LambdaQueryWrapper<BizExportOrderBase>()
                    .in(BizExportOrderBase::getCode, exportOrderCodes)
                    .eq(BizExportOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));

            Map<String, BizExportOrderBase> exportOrderBaseMap =
                    exportOrderBases.stream().collect(Collectors.toMap(BizExportOrderBase::getCode, p -> p));
            for (BizPurchaseBaseImportVo importVo : baseList) {
                if (!exportOrderCodes.contains(importVo.getSourceOrderCode())) {
                    continue;
                }
                BizExportOrderBase exportOrderBase = exportOrderBaseMap.get(importVo.getSourceOrderCode());
                if (Objects.isNull(exportOrderBase)) {
                    throw new ServiceException(BusinessCenterErrorCode.E39532, importVo.getOrderCode());
                }
                SysUser createUser = userMap.get(importVo.getSourcePreparedCode());
                if (Objects.isNull(createUser)) {
                    throw new ServiceException(BusinessCenterErrorCode.E39533, importVo.getOrderCode());
                }
                if (!createUser.getRealName().equals(exportOrderBase.getCreateName())) {
                    errorSourcePreparedName.add(importVo.getSourceOrderCode());
                } else {
                    importVo.setSourceType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                    importVo.setSourceOrderId(exportOrderBase.getId());
                    importVo.setSourceOrderBy(exportOrderBase.getCreateName());
                }
            }
        }
    }

    private void checkDomestic(List<BizPurchaseBaseImportVo> baseList,
                               Map<String, SysUser> userMap,
                               List<String> errorSourcePreparedName) {
        List<String> domesticOrderCodes = baseList.stream()
                .filter(item -> ObjectUtil.equals(item.getSourceTypeName(),
                        BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc()))
                .map(BizPurchaseBaseImportVo::getSourceOrderCode).toList();
        // 单号校验
        if (CollUtil.isNotEmpty(domesticOrderCodes)) {
            List<BizDomesticOrderBase> domesticOrderBases = domesticOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                            .in(BizDomesticOrderBase::getOrderCode, domesticOrderCodes)
                            .eq(BizDomesticOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));
            Map<String, BizDomesticOrderBase> domesticOrderBaseMap =
                    domesticOrderBases.stream().collect(Collectors.toMap(BizDomesticOrderBase::getOrderCode, Function.identity()));

            //源制单人校验
            for (BizPurchaseBaseImportVo importVo : baseList) {
                if (ObjectUtil.equals(importVo.getSourceTypeName(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc())) {
                    BizDomesticOrderBase domesticOrderBase = domesticOrderBaseMap.get(importVo.getSourceOrderCode());
                    if (Objects.isNull(domesticOrderBase)) {
                        throw new ServiceException(BusinessCenterErrorCode.E39532, importVo.getOrderCode());
                    }
                    SysUser createUser = userMap.get(importVo.getSourcePreparedCode());
                    if (Objects.isNull(createUser)) {
                        throw new ServiceException(BusinessCenterErrorCode.E39533, importVo.getOrderCode());
                    }
                    if (ObjectUtil.isNotNull(importVo.getSourcePreparedCode())
                            && !createUser.getRealName().equals(domesticOrderBase.getPreparedName())) {
                        errorSourcePreparedName.add(importVo.getSourceOrderCode());
                    } else {
                        importVo.setSourceType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                        importVo.setSourceOrderId(domesticOrderBase.getOrderId());
                        importVo.setSourceOrderBy(domesticOrderBase.getPreparedName());
                    }
                }
            }

        }
    }

    private void checkGift(List<BizPurchaseBaseImportVo> baseList,
                           Map<String, SysUser> userMap,
                           List<String> errorSourcePreparedName) {
        List<String> giftCodes = baseList.stream()
                .filter(item -> ObjectUtil.equals(item.getSourceTypeName(),
                        BizSourceBillTypeEnum.GIVEAWAY_ORDER.getDesc()))
                .map(BizPurchaseBaseImportVo::getSourceOrderCode).toList();
        // 单号校验
        if (CollUtil.isNotEmpty(giftCodes)) {
            List<BizGiveawayOrderBase> giveawayOrderBases = giveawayOrderBaseService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizGiveawayOrderBase>()
                            .in(BizGiveawayOrderBase::getOrderCode, giftCodes)
                            .eq(BizGiveawayOrderBase::getOrgId, SecurityUtil.getUser().getOrgId()));
            Map<String, BizGiveawayOrderBase> giveawayOrderBaseMap =
                    giveawayOrderBases.stream().collect(Collectors.toMap(BizGiveawayOrderBase::getOrderCode, Function.identity()));

            //源制单人校验
            for (BizPurchaseBaseImportVo importVo : baseList) {
                if (ObjectUtil.equals(importVo.getSourceTypeName(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getDesc())) {
                    BizGiveawayOrderBase giveawayOrderBase = giveawayOrderBaseMap.get(importVo.getSourceOrderCode());
                    if (Objects.isNull(giveawayOrderBase)) {
                        throw new ServiceException(BusinessCenterErrorCode.E39532, importVo.getOrderCode());
                    }
                    SysUser createUser = userMap.get(importVo.getSourcePreparedCode());
                    if (Objects.isNull(createUser)) {
                        throw new ServiceException(BusinessCenterErrorCode.E39533, importVo.getOrderCode());
                    }
                    if (ObjectUtil.isNotNull(importVo.getSourcePreparedCode())
                            && !createUser.getRealName().equals(giveawayOrderBase.getCreateName())) {
                        errorSourcePreparedName.add(importVo.getSourceOrderCode());
                    } else {
                        importVo.setSourceType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                        importVo.setSourceOrderId(giveawayOrderBase.getOrderId());
                        importVo.setSourceOrderBy(giveawayOrderBase.getCreateName());
                    }
                }
            }

        }
    }

    private void orderCodeValid(List<BizPurchaseBaseImportVo> baseList) {
        List<String> codes = baseList.stream().map(BizPurchaseBaseImportVo::getOrderCode).filter(StrUtil::isNotBlank).toList();
        long count = codes.stream().distinct().count();
        if (codes.size() != count) {

            throw new ServiceException(CommonErrorCode.THERE_ARE_DUPLICATE_DATA_FOR_THE_DOCUMENT_CODE);
        }
        List<BizPurchaseOrderBase> orderBases = purchaseOrderService.list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                .in(BizPurchaseOrderBase::getOrderCode, codes));
        if (CollUtil.isNotEmpty(orderBases)) {
            List<String> existentPdCode = orderBases.stream().map(BizPurchaseOrderBase::getOrderCode).toList();
            String errorNameStr = CharSequenceUtil.join(",", existentPdCode);
            throw new ServiceException(BusinessCenterErrorCode.DOCUMENT_NUMBER_ALREADY_EXISTS, errorNameStr);
        }
    }

}


