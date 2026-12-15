package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderFinance;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderTrade;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizCollectionTermEnum;
import com.huake.erp.business.enums.BizOrderBooleanEnum;
import com.huake.erp.business.enums.BizOrderBooleanIntegerEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.enums.BizOrderDeliveryDateTypeEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizOrderTaxRefundMethodEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizSchemeNameEnum;
import com.huake.erp.business.enums.BizTradeTermNameEnum;
import com.huake.erp.business.util.HtmlLabelUtil;
import com.huake.erp.business.util.ValidatorUtil;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import com.huake.erp.business.vo.req.file.BizExportOrderBaseImportVo;
import com.huake.erp.business.vo.req.file.BizExportOrderProductImportVo;
import com.huake.erp.business.vo.req.file.BizOrderCostImportVo;
import com.huake.erp.business.vo.req.file.BizOrderTransPlanImportVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderSaleTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出口订单文件处理(主要是导入/导出) 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service
@Slf4j
public class BizExportOrderFileService {

    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;

    @Resource
    private BizExportOrderProductService bizExportOrderProductService;

    @Resource
    private BizExportOrderTradeService bizExportOrderTradeService;

    @Resource
    private BizCostService bizCostService;

    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;

    @Resource
    private BizExportOrderFinanceService bizExportOrderFinanceService;

    @Resource
    private BizExportMarkService bizExportMarkService;

    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;

    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;

    @Resource
    private PdInfoSpuService pdInfoSpuService;

    /**
     * 出口订单导入操作
     *
     * @param file 导入的文件
     * @return 返回数据
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> excelImport(MultipartFile file) throws IOException {
        int sheetIndex = 0;
        // 基础信息
        List<BizExportOrderBaseImportVo> baseList = EasyExcelFactory.read(file.getInputStream())
                .head(BizExportOrderBaseImportVo.class).sheet(sheetIndex++)
                .headRowNumber(NumberConstants.THREE).doReadSync();
        // 商品信息
        List<BizExportOrderProductImportVo> productList = EasyExcelFactory.read(file.getInputStream())
                .head(BizExportOrderProductImportVo.class).sheet(sheetIndex++)
                .headRowNumber(NumberConstants.FOUR).doReadSync();
        // 费用信息
        List<BizOrderCostImportVo> costList = EasyExcelFactory.read(file.getInputStream())
                .head(BizOrderCostImportVo.class)
                .sheet(sheetIndex++)
                .headRowNumber(NumberConstants.FOUR)
                .doReadSync();
        // 运输方案信息
        List<BizOrderTransPlanImportVo> transPlanList = EasyExcelFactory.read(file.getInputStream())
                .head(BizOrderTransPlanImportVo.class).sheet(sheetIndex)
                .headRowNumber(NumberConstants.FOUR).doReadSync();

        // 全部数据校验(是否可以和基础数据对应上)
        BaseResult<Object> result = checkData(baseList, productList, costList, transPlanList);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 封装基础数据
        List<BizExportOrderBase> orderBaseList = convertBaseInfo(baseList);
        Map<String, BizExportOrderBase> baseMap = orderBaseList.stream()
                .collect(Collectors.toMap(BizExportOrderBase::getCode, Function.identity()));

        // 封装产品数据
        List<BizExportOrderProduct> orderProductList = convertProduct(baseMap, productList);

        // 封装费用信息
        List<BizCost> bizCostList = convertCost(baseMap, costList);

        // 封装运输方案信息
        List<BizOrderTransPlanCard> orderTransPlanCards = convertTransPlan(baseMap, transPlanList, SecurityUtil.getUser());

        // 封装交易信息
        List<BizExportOrderTrade> tradeList = convertTrade(baseMap, baseList);

        // 封装财务信息
        List<BizExportOrderFinance> orderFinanceList = convertFinance(baseMap, baseList);

        // 唛头信息处理
        List<BizExportMark> exportMarkList = convertMark(baseMap, baseList);

        saveData(orderBaseList, orderProductList, bizCostList, tradeList, orderTransPlanCards, orderFinanceList,
                exportMarkList);
        return BaseResult.ofSuccess();
    }

    /**
     * 出口订单导出
     *
     * @param orderSelVo 查询条件
     * @param response   响应方式
     */
    public void excelExport(BizExportOrderSelVo orderSelVo, HttpServletResponse response) throws IOException {
        ExcelUtil.setMetaData(response);
        SecurityUserInfo user = SecurityUtil.getUser();
        bizExportOrderBaseService.setData(orderSelVo, user);
        // 出口订单信息
        List<Long> exportOdIdList =
                bizExportOrderBaseService.getBaseMapper().listExportIdByBizExportOrderSelVo(orderSelVo);

        org.springframework.core.io.Resource resource = new ClassPathResource("templates/exportOrderExportExcel.xlsx");
        ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                .withTemplate(resource.getInputStream())
                .excelType(ExcelTypeEnum.XLSX)
                .build();

        // 无订单信息 导出模板即可
        if (CollUtil.isEmpty(exportOdIdList)) {
            excelWriter.finish();
            return;
        }

        // 出口订单基础信息
        List<BizExportOrderBase> orderBaseList = bizExportOrderBaseService.listByIds(exportOdIdList);
        // 订单排序
        orderBaseList.sort((o1, o2) -> {
            int index1 = exportOdIdList.indexOf(o1.getId());
            int index2 = exportOdIdList.indexOf(o2.getId());
            return (index1 == -1 || index2 == -1) ? (index2 - index1) : (index1 - index2);
        });

        // 出口订单产品信息
        List<BizExportOrderProduct> productList = bizExportOrderProductService.getProductDetailByExportOrderIds(exportOdIdList);

        // 费用信息
        List<BizCost> costList = bizCostService.getCostListByBillId(exportOdIdList);

        // 出口订单交易信息
        List<BizExportOrderTrade> tradeList = bizExportOrderTradeService.getTradeByExportOrdIdList(exportOdIdList);

        // 运输方案信息
        Map<Long, BizOrderTransPlanCard> transPlanCards = bizOrderTransPlanService.getTransPlanBySaleIds(exportOdIdList);
        // 财务信息
        List<BizExportOrderFinance> financeList =
                bizExportOrderFinanceService.getFinanceByExportOrdIdList(exportOdIdList);

        // 出口订单物流信息
        List<BizExportMark> logisticsList =
                bizExportMarkService.getLogisticsInformationByExportOrdIdList(exportOdIdList);


        int index = 0;
        List<BizExportOrderBaseImportVo> baseList = assembleImportBase(orderBaseList, tradeList, financeList,
                logisticsList);
        ExcelUtil.writeSheet(excelWriter, index++, NumberConstants.ZERO, baseList);

        List<BizExportOrderProductImportVo> productImportList = assembleImportProduct(orderBaseList, productList);
        ExcelUtil.writeSheet(excelWriter, index++, NumberConstants.ZERO, productImportList);


        List<BizOrderCostImportVo> costImportList = assembleImportCost(orderBaseList, costList);
        ExcelUtil.writeSheet(excelWriter, index++, NumberConstants.ZERO, costImportList);

        List<BizOrderTransPlanImportVo> transPlanImportList = assembleImportTransPlan(orderBaseList, transPlanCards);
        ExcelUtil.writeSheet(excelWriter, index, NumberConstants.ZERO, transPlanImportList);

        ExcelUtil.close(excelWriter, response);
    }


    /**
     * 组装出口订单基础信息
     *
     * @param orderBaseList 出口订单基础信息
     * @param tradeList     出口订单交易信息
     * @param financeList   出口订单财务信息
     * @param logisticsList 出口订单物流信息
     * @return 封装好的基础信息
     */
    private List<BizExportOrderBaseImportVo> assembleImportBase(List<BizExportOrderBase> orderBaseList,
                                                                List<BizExportOrderTrade> tradeList,
                                                                List<BizExportOrderFinance> financeList,
                                                                List<BizExportMark> logisticsList) {
        List<BizExportOrderBaseImportVo> result = Lists.newArrayListWithCapacity(orderBaseList.size());
        Map<Long, BizExportOrderTrade> tradeMap = tradeList.stream()
                .collect(Collectors.toMap(BizExportOrderTrade::getExportOdId, Function.identity()));
        Map<Long, BizExportOrderFinance> financeMap = financeList.stream()
                .collect(Collectors.toMap(BizExportOrderFinance::getExportOdId, Function.identity()));
        Map<Long, BizExportMark> logisticsMap = logisticsList.stream()
                .collect(Collectors.toMap(BizExportMark::getExportOdId, Function.identity()));

        for (BizExportOrderBase orderBase : orderBaseList) {
            BizExportOrderBaseImportVo baseImportVo = new BizExportOrderBaseImportVo();
            BeanUtil.copyProperties(orderBase, baseImportVo);

            // 销售类型
            baseImportVo.setSaleTypeName(BizOrderSaleTypeEnum.getDescByValue(orderBase.getSaleType()));

            // 销售方式
//            baseImportVo.setSaleMethodName(BizOrderSaleMethodEnum.getDescByValue(orderBase.getSaleMethod()));

            // 交易信息
            BizExportOrderTrade trade = tradeMap.get(orderBase.getId());
            if (Objects.nonNull(trade)) {
                // 贸易术语
                baseImportVo.setTradeTermName(BizTradeTermNameEnum.getDescByValue(trade.getTradeTerm()));
                // 是否报关
                baseImportVo.setDeclareCustomsName(BizOrderBooleanEnum.getDescByBoolVal(trade.getDeclareCustoms()));
                // 是否商检
                baseImportVo.setCommodityInspectionName(
                        BizOrderBooleanEnum.getDescByBoolVal(trade.getCommodityInspection()));

                baseImportVo.setDestinationCountryName(trade.getDestinationCountryCnName());
                baseImportVo.setDestinationPortName(trade.getDestinationPortCnName());
                baseImportVo.setPortShipmentName(trade.getPortShipmentCnName());
                baseImportVo.setClauseName(trade.getClauseName());
                baseImportVo.setClauseContent(HtmlLabelUtil.replaceAllLabel(trade.getClauseContent()));
                baseImportVo.setReplenishClauseContent(
                        HtmlLabelUtil.replaceAllLabel(trade.getReplenishClauseContent()));
            }

            // 财务信息
            BizExportOrderFinance finance = financeMap.get(orderBase.getId());
            if (Objects.nonNull(finance)) {
                // 是否含税
                baseImportVo.setTaxName(BizOrderBooleanEnum.getDescByBoolVal(finance.getTax()));
                // 收款条件
//                baseImportVo.setCollectionTermName(BizCollectionTermEnum.getDescByValue(finance.getCollectionTerm()));
                // 退税方式
//                baseImportVo.setTaxRefundMethodName(
//                        BizOrderTaxRefundMethodEnum.getDescByValue(finance.getTaxRefundMethod()));
//                baseImportVo.setSettlementMethodName(finance.getSettlementMethodName());
                baseImportVo.setCollectionAccountName(finance.getCollectionAccountName());
                baseImportVo.setAccountName(finance.getAccountName());
                baseImportVo.setBankName(finance.getBankName());
                baseImportVo.setBankAccount(finance.getBankAccount());
                baseImportVo.setSwiftAccount(finance.getSwiftAccount());
                baseImportVo.setBankAddress(finance.getBankAddress());
//                baseImportVo.setCreditCode(finance.getCreditCode());
//                baseImportVo.setCreditDate(finance.getCreditDate());
//                baseImportVo.setCreditAmount(finance.getCreditAmount());
//                baseImportVo.setShipmentDate(finance.getShipmentDate());
//                baseImportVo.setCollectionPeriod(finance.getCollectionPeriod());
//                baseImportVo.setTermDescription(finance.getTermDescription());
            }

            BizExportMark exportMark = logisticsMap.get(orderBase.getId());
            if (Objects.nonNull(exportMark)) {
                baseImportVo.setFrontMarkDescription(exportMark.getFrontMarkDescription());
                baseImportVo.setSideMarkDescription(exportMark.getSideMarkDescription());
            }

            result.add(baseImportVo);
        }

        return result;
    }

    /**
     * 组装出口订单产品信息
     *
     * @param orderBaseList 出口订单基础信息
     * @param productList   出口订单产品信息
     * @return 需要输出的产品信息
     */
    private List<BizExportOrderProductImportVo> assembleImportProduct(List<BizExportOrderBase> orderBaseList,
                                                                      List<BizExportOrderProduct> productList) {
        List<BizExportOrderProductImportVo> result = Lists.newArrayList();

        Map<Long, List<BizExportOrderProduct>> productMap =
                productList.stream().collect(Collectors.groupingBy(BizExportOrderProduct::getExportOdId));
        for (BizExportOrderBase orderBase : orderBaseList) {
            List<BizExportOrderProduct> products = productMap.get(orderBase.getId());
            if (CollUtil.isEmpty(products)) {
                continue;
            }
            for (BizExportOrderProduct product : products) {
                BizExportOrderProductImportVo importVo = new BizExportOrderProductImportVo();
                BeanUtil.copyProperties(product, importVo);
                importVo.setCode(orderBase.getCode());
                importVo.setStockUpName(BizPdStockUpEnum.getNameByType(product.getStockUp()));
                result.add(importVo);
            }
        }
        return result;
    }

    /**
     * 组装封装的费用信息
     *
     * @param orderBaseList 出口订单基础信息
     * @param costList      费用信息
     * @return 需要输出的费用信息
     */
    private List<BizOrderCostImportVo> assembleImportCost(List<BizExportOrderBase> orderBaseList, List<BizCost> costList) {
        List<BizOrderCostImportVo> result = Lists.newArrayList();

        Map<Long, List<BizCost>> costMap = costList.stream().collect(Collectors.groupingBy(BizCost::getBillId));
        for (BizExportOrderBase orderBase : orderBaseList) {
            List<BizCost> bizCosts = costMap.get(orderBase.getId());
            if (CollUtil.isEmpty(bizCosts)) {
                continue;
            }
            for (BizCost bizCost : bizCosts) {
                BizOrderCostImportVo costImportVo = new BizOrderCostImportVo();
                BeanUtil.copyProperties(bizCost, costImportVo);
                costImportVo.setCode(orderBase.getCode());
                result.add(costImportVo);
            }
        }
        return result;
    }

    /**
     * 组装封装的运输方案信息
     *
     * @param orderBaseList 出口订单基础信息
     * @return 需要输出的费用信息
     */
    private List<BizOrderTransPlanImportVo> assembleImportTransPlan(List<BizExportOrderBase> orderBaseList,
                                                                    Map<Long, BizOrderTransPlanCard> transPlanCardMap) {
        List<BizOrderTransPlanImportVo> result = Lists.newArrayList();

        for (BizExportOrderBase orderBase : orderBaseList) {
            BizOrderTransPlanCard planCard = transPlanCardMap.get(orderBase.getId());
            if (Objects.isNull(planCard)) {
                continue;
            }
            for (BizOrderTransPlan transPlan : planCard.getTransPlans()) {
                BizOrderTransPlanImportVo transPlanImportVo = new BizOrderTransPlanImportVo();
                BeanUtil.copyProperties(transPlan, transPlanImportVo);
                transPlanImportVo.setCode(orderBase.getCode());
                transPlanImportVo.setTransportationModeName(
                        BizSchemeNameEnum.getDescByValue(transPlan.getTransportationModeId()));
                result.add(transPlanImportVo);
            }
        }
        return result;
    }

    /**
     * 数据持久化
     *
     * @param orderBaseList      出口订单基础信息
     * @param orderProductList   出口订单商品信息
     * @param bizCostList        出口订单费用信息
     * @param tradeList          出口订单交易信息
     * @param orderTransPlanList 出口订单运输方案信息
     * @param orderFinanceList   出口订单财务信息
     * @param exportMarkList     出口订单物流信息
     */
    private void saveData(List<BizExportOrderBase> orderBaseList, List<BizExportOrderProduct> orderProductList,
                          List<BizCost> bizCostList, List<BizExportOrderTrade> tradeList,
                          List<BizOrderTransPlanCard> orderTransPlanList, List<BizExportOrderFinance> orderFinanceList,
                          List<BizExportMark> exportMarkList) {
        if (CollUtil.isNotEmpty(orderBaseList)) {
            // 设置商品价格
            Map<Long, List<BizExportOrderProduct>> productMap = orderProductList
                    .stream().collect(Collectors.groupingBy(BizExportOrderProduct::getExportOdId));
            // 设置费用价格
            Map<Long, List<BizCost>> costMap = bizCostList.stream().collect(Collectors.groupingBy(BizCost::getBillId));
            // 设置总价格
            for (BizExportOrderBase orderBase : orderBaseList) {
                BigDecimal productAmount = BigDecimal.ZERO;
                if (CollUtil.isNotEmpty(productMap)) {
                    productAmount = productMap.get(orderBase.getId()).stream()
                            .map(BizExportOrderProduct::getOrderAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                }

                BigDecimal costAmount = BigDecimal.ZERO;
                if (CollUtil.isNotEmpty(costMap)) {
                    costAmount = costMap.get(orderBase.getId()).stream()
                            .map(BizCost::getCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
                }

                orderBase.setTotalProductAmount(productAmount);
                orderBase.setTotalExpensesAmount(costAmount);
                orderBase.setTotalOrderAmount(AmountUtil.addSevenPlaces(productAmount, costAmount));
            }
            bizExportOrderBaseService.saveBatch(orderBaseList);
        }
        if (CollUtil.isNotEmpty(orderProductList)) {
            bizExportOrderProductService.saveBatch(orderProductList);
        }
        if (CollUtil.isNotEmpty(bizCostList)) {
            bizCostService.saveBatch(bizCostList);
        }
        if (CollUtil.isNotEmpty(tradeList)) {
            bizExportOrderTradeService.saveBatch(tradeList);
        }
        if (CollUtil.isNotEmpty(orderTransPlanList)) {
            bizOrderTransPlanService.saveCardAndPlan(orderTransPlanList);
        }
        if (CollUtil.isNotEmpty(orderFinanceList)) {
            bizExportOrderFinanceService.saveBatch(orderFinanceList);
        }
        if (CollUtil.isNotEmpty(exportMarkList)) {
            bizExportMarkService.saveBatch(exportMarkList);
        }
    }

    /**
     * 转换出口订单基础信息
     *
     * @param baseList 导入的数据
     * @return 出口订单基础数据
     */
    private List<BizExportOrderBase> convertBaseInfo(List<BizExportOrderBaseImportVo> baseList) {
        List<BizExportOrderBase> result = Lists.newArrayList();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 根据客户名称获取客户信息 (和订单做关联)
        Set<String> customerNameSet = baseList.stream().map(BizExportOrderBaseImportVo::getCustomerName)
                .collect(Collectors.toSet());
        LambdaQueryWrapper<CrmCustomerBase> lambdaQueryWrapper = new LambdaQueryWrapper<CrmCustomerBase>()
                .select(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerName,
                        CrmCustomerBase::getCustomerCode)
                .eq(CrmCustomerBase::getOrgId, user.getOrgId())
                .in(CrmCustomerBase::getCustomerName, customerNameSet);
        List<CrmCustomerBase> customerBaseList = crmCustomerBaseService.list(lambdaQueryWrapper);
        Map<String, CrmCustomerBase> customerMap = customerBaseList.stream()
                .collect(Collectors.toMap(CrmCustomerBase::getCustomerName, Function.identity()));


        for (BizExportOrderBaseImportVo baseImportVo : baseList) {
            BizExportOrderBase base = new BizExportOrderBase();
            BeanUtil.copyProperties(baseImportVo, base);

            CrmCustomerBase crmCustomerBase = customerMap.get(base.getCustomerName());
            if (Objects.nonNull(crmCustomerBase)) {
                base.setCustomerId(crmCustomerBase.getCustomerId());
                base.setCustomerCode(crmCustomerBase.getCustomerCode());
            }

            // 特殊文件处理
            base.setSaleType(BizOrderSaleTypeEnum.getValueByDesc(baseImportVo.getSaleTypeName()));
            base.setId(IdWorker.getId(base));
            base.setOrgId(user.getOrgId());
            base.setFlowState(PcsFlowStateEnum.AGREED.getCode());
            base.setDocumentStatus(BizOrderStatusEnum.COMPLETED.getValue());
            base.setShipmentStatus(WmsShipmentStatusEnum.IS_OUTBOUND.getStatus());
            base.setReceiptStatus(BizReceiptStatusEnum.RECEIPTED.getValue());
            base.setWarehousingStatus(WmsEntryStatusEnum.IS_ENTRY.getEntryStatus());
            base.setSource(BizOrderSourceEnum.IMPORT.getValue());
            setBaseData(base);
            result.add(base);
        }
        return result;
    }

    /**
     * 转换出口订单产品信息
     *
     * @param baseMap     基础数据
     * @param productList 导入的产品数据
     * @return 出口订单基础数据
     */
    private List<BizExportOrderProduct> convertProduct(Map<String, BizExportOrderBase> baseMap,
                                                       List<BizExportOrderProductImportVo> productList) {
        Set<String> pdCodeList = productList.stream()
                .map(BizExportOrderProductImportVo::getPdCode).collect(Collectors.toSet());
        // 根据产品编码获取产品信息
        LambdaQueryWrapper<PdInfoSpu> lambdaQueryWrapper = new LambdaQueryWrapper<PdInfoSpu>()
                .select(PdInfoSpu::getPdCode, PdInfoSpu::getPdId)
                .eq(PdInfoSpu::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(PdInfoSpu::getPdCode, pdCodeList);
        List<PdInfoSpu> pdInfoSpuList = pdInfoSpuService.list(lambdaQueryWrapper);
        Map<String, Long> productMap = pdInfoSpuList.stream()
                .collect(Collectors.toMap(PdInfoSpu::getPdCode, PdInfoSpu::getPdId));

        // 通过产品ID获取品牌信息
        List<Long> pdIdList = pdInfoSpuList.stream().map(PdInfoSpu::getPdId).distinct().toList();
        List<PdInfoSpuBrandVo> pdBrands = pdInfoSpuTwoService.queryPdBrandByPdIds(pdIdList);
        Map<Long, PdInfoSpuBrandVo> pdBrandMap = pdBrands.stream().collect(Collectors.toMap(PdInfoSpuBrandVo::getPdId, Function.identity(), (k1, k2) -> k1));

        List<BizExportOrderProduct> result = Lists.newArrayList();
        for (BizExportOrderProductImportVo bizExportOrderProductImportVo : productList) {
            BizExportOrderProduct product = new BizExportOrderProduct();
            BeanUtil.copyProperties(bizExportOrderProductImportVo, product);
            product.setPdId(productMap.get(product.getPdCode()));
            product.setStockUp(BizPdStockUpEnum.getTypeByName(bizExportOrderProductImportVo.getStockUpName()));
            BizExportOrderBase orderBase = baseMap.get(bizExportOrderProductImportVo.getCode());
            if (Objects.nonNull(orderBase)) {
                product.setExportOdId(orderBase.getId());
                product.setCurrencyName(orderBase.getCurrencyName());
            }
            if (pdBrandMap.containsKey(product.getPdId())) {
                PdInfoSpuBrandVo pdBrand = pdBrandMap.getOrDefault(product.getPdId(), new PdInfoSpuBrandVo());
                product.setBrandId(pdBrand.getBrandId());
                product.setBrandNameCn(pdBrand.getBrandNameCn());
                product.setBrandNameEn(pdBrand.getBrandNameEn());
            }
            result.add(product);
        }
        return result;
    }

    /**
     * 转换出口订单费用信息
     *
     * @param baseMap  出口订单基础信息
     * @param costList 导入的费用数据
     * @return 出口订单基础数据
     */
    private List<BizCost> convertCost(Map<String, BizExportOrderBase> baseMap,
                                      List<BizOrderCostImportVo> costList) {
        List<BizCost> result = Lists.newArrayList();
        for (BizOrderCostImportVo bizOrderCostImportVo : costList) {
            BizCost cost = new BizCost();
            BeanUtil.copyProperties(bizOrderCostImportVo, cost);
            BizExportOrderBase orderBase = baseMap.get(bizOrderCostImportVo.getCode());
            cost.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            if (Objects.nonNull(orderBase)) {
                cost.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                cost.setBillId(orderBase.getId());
                cost.setCurrencyName(orderBase.getCurrencyName());
            }
            setBaseData(cost);
            result.add(cost);
        }
        return result;
    }

    /**
     * 转换出口订单运输方案信息
     *
     * @param baseMap       出口订单基础信息
     * @param transPlanList 导入的交易信息数据
     * @param user
     * @return 出口订单基础数据
     */
    private List<BizOrderTransPlanCard> convertTransPlan(Map<String, BizExportOrderBase> baseMap,
                                                         List<BizOrderTransPlanImportVo> transPlanList,
                                                         SecurityUserInfo user) {
        Map<String, List<BizOrderTransPlanImportVo>> transMap = transPlanList.stream().collect(Collectors.groupingBy(BizOrderTransPlanImportVo::getCode));
        List<BizOrderTransPlanCard> cards = Lists.newArrayList();
        Date updateTime = new Date();
        for (Map.Entry<String, List<BizOrderTransPlanImportVo>> entry : transMap.entrySet()) {
            BizExportOrderBase orderBase = baseMap.get(entry.getKey());
            if (Objects.isNull(orderBase)) {
                continue;
            }
            BizOrderTransPlanCard card = new BizOrderTransPlanCard();
            card.setCardId(IdWorker.getId());
            card.setBillId(orderBase.getId());
            card.setBillType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            card.setUpdateTime(updateTime);
            card.setOrgId(user.getOrgId());
            card.setTenantId(user.getTenantId());
            List<BizOrderTransPlan> trans = Lists.newArrayList();
            for (BizOrderTransPlanImportVo bizOrderTransPlanImportVo : entry.getValue()) {
                BizOrderTransPlan bizOrderTransPlan = new BizOrderTransPlan();
                BeanUtil.copyProperties(bizOrderTransPlanImportVo, bizOrderTransPlan);
                bizOrderTransPlan.setCardId(card.getCardId());
                bizOrderTransPlan.setCurrencyName(orderBase.getCurrencyName());
                bizOrderTransPlan.setCreateTime(orderBase.getCreateTime());
                bizOrderTransPlan.setCreateName(orderBase.getCreateName());
                bizOrderTransPlan.setTransportationModeId(
                        BizSchemeNameEnum.getValueByDesc(bizOrderTransPlanImportVo.getTransportationModeName()));
                trans.add(bizOrderTransPlan);
            }
            card.setTransPlans(trans);
            cards.add(card);
        }
        return cards;
    }

    /**
     * 转换出口订单交易信息
     *
     * @param baseMap  出口订单基础信息
     * @param baseList 导入的交易信息数据
     * @return 出口订单交易信息
     */
    private List<BizExportOrderTrade> convertTrade(Map<String, BizExportOrderBase> baseMap,
                                                   List<BizExportOrderBaseImportVo> baseList) {
        List<BizExportOrderTrade> result = Lists.newArrayList();
        for (BizExportOrderBaseImportVo baseImportVo : baseList) {
            BizExportOrderTrade trade = new BizExportOrderTrade();
            BeanUtil.copyProperties(baseImportVo, trade);
            BizExportOrderBase orderBase = baseMap.get(baseImportVo.getCode());
            trade.setTradeTerm(BizTradeTermNameEnum.getValueByDesc(baseImportVo.getTradeTermName()));
            trade.setDeclareCustoms(BizOrderBooleanEnum.getBoolByDesc(baseImportVo.getDeclareCustomsName()));
            trade.setCommodityInspection(
                    BizOrderBooleanEnum.getBoolByDesc(baseImportVo.getCommodityInspectionName()));
            if (Objects.nonNull(orderBase)) {
                trade.setExportOdId(orderBase.getId());
                if (Objects.nonNull(orderBase.getDeliveryDate())) {
                    trade.setDeliveryDate(orderBase.getDeliveryDate());
                    trade.setDeliveryDateType(BizOrderDeliveryDateTypeEnum.SPECIFY_DATE.getValue());
                }
            }
            result.add(trade);
        }
        return result;
    }

    /**
     * 封装出口订单财务信息
     *
     * @param baseMap  出口订单基础信息
     * @param baseList 出口订单财务信息
     * @return 出口订单财务信息
     */
    private List<BizExportOrderFinance> convertFinance(Map<String, BizExportOrderBase> baseMap,
                                                       List<BizExportOrderBaseImportVo> baseList) {
        List<BizExportOrderFinance> result = Lists.newArrayList();
        for (BizExportOrderBaseImportVo baseImportVo : baseList) {
            BizExportOrderFinance finance = new BizExportOrderFinance();
            BeanUtil.copyProperties(baseImportVo, finance);
            finance.setTax(BizOrderBooleanEnum.getBoolByDesc(baseImportVo.getTaxName()));

            BizExportOrderBase orderBase = baseMap.get(baseImportVo.getCode());
            if (Objects.nonNull(orderBase)) {
                finance.setExportOdId(orderBase.getId());
            }

            result.add(finance);
        }

        return result;
    }

    /**
     * 唛头信息转换
     *
     * @param baseMap  出口订单基础信息
     * @param baseList 唛头信息
     * @return 封装后的唛头信息
     */
    private List<BizExportMark> convertMark(Map<String, BizExportOrderBase> baseMap, List<BizExportOrderBaseImportVo> baseList) {
        List<BizExportMark> result = Lists.newArrayList();
        for (BizExportOrderBaseImportVo baseImportVo : baseList) {
            BizExportMark exportMark = new BizExportMark();
            BeanUtil.copyProperties(baseImportVo, exportMark);
            BizExportOrderBase orderBase = baseMap.get(baseImportVo.getCode());
            if (Objects.nonNull(orderBase)) {
                exportMark.setExportOdId(orderBase.getId());
            }
            result.add(exportMark);
        }
        return result;
    }

    /**
     * 通用基础数据设置
     *
     * @param baseData 基础数据
     */
    private void setBaseData(BaseModel baseData) {
        if (Objects.isNull(baseData)) {
            return;
        }
        baseData.setCreateTime(new Date());
        baseData.setUpdateTime(new Date());
    }

    /**
     * 全部数据校验
     *
     * @param baseList      基础信息
     * @param productList   产品信息
     * @param costList      费用信息
     * @param transPlanList 运输方案信息
     * @return 是否有误
     */
    private BaseResult<Object> checkData(List<BizExportOrderBaseImportVo> baseList,
                                         List<BizExportOrderProductImportVo> productList,
                                         List<BizOrderCostImportVo> costList,
                                         List<BizOrderTransPlanImportVo> transPlanList) {
        // 基础信息校验
        BaseResult<Object> result = checkBaseData(baseList);
        if (Objects.nonNull(result)) {
            return result;
        }

        Map<String, BizExportOrderBaseImportVo> baseMap = baseList.stream()
                .collect(Collectors.toMap(BizExportOrderBaseImportVo::getCode, Function.identity()));
        // 产品信息校验
        result = checkProductData(baseMap, productList);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 费用信息校验
        result = checkCost(baseMap, costList);
        if (Objects.nonNull(result)) {
            return result;
        }

        // 运输方案校验
        return checkTransPlanList(baseMap, transPlanList);
    }

    /**
     * 基础信息数据校验
     *
     * @param baseList 基础信息
     * @return 基础信息是否有误
     */
    private BaseResult<Object> checkBaseData(List<BizExportOrderBaseImportVo> baseList) {
        if (CollUtil.isEmpty(baseList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_NO_ORDER_ERROR);
        }
        // 数据为空校验
        String errorMessage = ValidatorUtil.validateListFast(baseList);
        if (StringUtils.isNotBlank(errorMessage)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_ORDER_IMPORT_ERROR.getCode(), errorMessage);
        }

        // 销售类型判断
        if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getSaleTypeName()))
                .anyMatch(data -> !BizOrderSaleTypeEnum.exists(data.getSaleTypeName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_SALE_TYPE_ERROR);
        }

        // 销售方式类型判断
      /*  if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getSaleMethodName()))
                .anyMatch(data -> !BizOrderSaleMethodEnum.exists(data.getSaleMethodName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_SALE_METHOD_ERROR);
        }*/

        // 贸易术语类型判断
        if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getTradeTermName()))
                .anyMatch(data -> !BizTradeTermNameEnum.exists(data.getTradeTermName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_TRADE_TERM_ERROR);
        }

        // 是否报关判断
        if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getDeclareCustomsName()))
                .anyMatch(data -> !BizOrderBooleanIntegerEnum.exists(data.getDeclareCustomsName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_DECLARE_CUSTOMS_ERROR);
        }

        // 是否商检判断
        if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getCommodityInspectionName()))
                .anyMatch(data -> !BizOrderBooleanIntegerEnum.exists(data.getCommodityInspectionName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_COMMODITY_INSPECTION_ERROR);
        }

        // 是否含税判断
        if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getTaxName()))
                .anyMatch(data -> !BizOrderBooleanIntegerEnum.exists(data.getTaxName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_TAX_ERROR);
        }

        // 收款条件判断
        if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getCollectionTermName()))
                .anyMatch(data -> !BizCollectionTermEnum.exists(data.getCollectionTermName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_COLLECTION_TERM_ERROR);
        }

        // 退税方式判断
        if (baseList.stream().filter(data -> StringUtils.isNotBlank(data.getTaxRefundMethodName()))
                .anyMatch(data -> !BizOrderTaxRefundMethodEnum.exists(data.getTaxRefundMethodName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_TAX_REFUND_METHOD_ERROR);
        }

        // 数据编码是否存在重复校验  本次上传以及数据库的数据编码校验
        Map<String, Long> codeMap = baseList.stream()
                .collect(Collectors.groupingBy(BizExportOrderBaseImportVo::getCode, Collectors.counting()));
        List<Map.Entry<String, Long>> list = codeMap.entrySet().stream()
                .filter(entry -> entry.getValue().compareTo(NumberConstants.LONG_ONE) > 0)
                .toList();
        if (CollUtil.isNotEmpty(list)) {
            String msg = String.format(BusinessCenterErrorCode.BIZ_IMPORT_REPEAT_CODE.getMessage(),
                    list.get(0).getKey());
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_REPEAT_CODE.getCode(), msg);
        }

        // 判断数据库是否存在相同的订单编号
        LambdaQueryWrapper<BizExportOrderBase> wrapper = new LambdaQueryWrapper<BizExportOrderBase>()
                .eq(BizExportOrderBase::getOrgId, SecurityUtil.getUser().getOrgId())
                .in(BizExportOrderBase::getCode, codeMap.keySet());
        List<BizExportOrderBase> queryList = bizExportOrderBaseService.list(wrapper);
        if (CollUtil.isNotEmpty(queryList)) {
            String msg = String.format(BusinessCenterErrorCode.BIZ_IMPORT_REPEAT_CODE.getMessage(),
                    queryList.get(0).getCode());
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_REPEAT_CODE.getCode(), msg);
        }
        return null;
    }

    /**
     * 商品信息数据校验
     *
     * @param baseMap     出口订单基础信息
     * @param productList 商品信息
     * @return 产品信息是否有误
     */
    private BaseResult<Object> checkProductData(Map<String, BizExportOrderBaseImportVo> baseMap,
                                                List<BizExportOrderProductImportVo> productList) {
        if (CollUtil.isEmpty(productList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_NO_PRODUCT_ERROR);
        }
        String errorMessage = ValidatorUtil.validateListFast(productList);
        if (StringUtils.isNotBlank(errorMessage)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_ORDER_IMPORT_ERROR.getCode(), errorMessage);
        }

        // 校验每个出口订单都存在商品信息
        List<String> productCodes = productList.stream().map(BizExportOrderProductImportVo::getCode).toList();
        List<String> noCodeOrder = baseMap.keySet().stream().filter(key -> !productCodes.contains(key)).toList();
        if (CollUtil.isNotEmpty(noCodeOrder)) {
            String msg = String.format(BusinessCenterErrorCode.BIZ_IMPORT_ORDER_LACK_PRODUCT_ERROR.getMessage(),
                    String.join(",", noCodeOrder));
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_ORDER_LACK_PRODUCT_ERROR.getCode(), msg);
        }

        // 判断code是否存在关联
        List<String> noExistsCodeList = productList.stream()
                .map(BizExportOrderProductImportVo::getCode).filter(code -> !baseMap.containsKey(code)).toList();
        // 校验code是否正确
        if (CollUtil.isNotEmpty(noExistsCodeList)) {
            String msg = String.format(BusinessCenterErrorCode.BIZ_IMPORT_PRODUCT_CODE_ERROR.getMessage(),
                    noExistsCodeList.get(0));
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_PRODUCT_CODE_ERROR.getCode(), msg);
        }

        // 判断备货方式是否有误
        if (productList.stream().filter(data -> StringUtils.isNotBlank(data.getStockUpName()))
                .anyMatch(product -> !BizPdStockUpEnum.exists(product.getStockUpName()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_PRODUCT_STOCK_UP_ERROR);
        }
        return null;
    }

    /**
     * 费用信息校验
     *
     * @param baseMap  基础数据
     * @param costList 费用信息
     * @return 费用信息是否有误
     */
    private BaseResult<Object> checkCost(Map<String, BizExportOrderBaseImportVo> baseMap,
                                         List<BizOrderCostImportVo> costList) {
        if (CollUtil.isEmpty(costList)) {
            return null;
        }
        String errorMessage = ValidatorUtil.validateListFast(costList);
        if (StringUtils.isNotBlank(errorMessage)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_ORDER_IMPORT_ERROR.getCode(), errorMessage);
        }

        // 判断费用信息是否关联到出口订单
        List<String> noExistsCodeList = costList.stream()
                .map(BizOrderCostImportVo::getCode).filter(code -> !baseMap.containsKey(code)).toList();
        if (CollUtil.isNotEmpty(noExistsCodeList)) {
            String msg = String.format(BusinessCenterErrorCode.BIZ_IMPORT_COST_CODE_ERROR.getMessage(),
                    noExistsCodeList.get(0));
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_COST_CODE_ERROR.getCode(), msg);
        }
        return null;
    }

    /**
     * 运输方案信息校验
     *
     * @param baseMap       基础数据
     * @param transPlanList 运输方案
     * @return 运输方案信息是否有误
     */
    private BaseResult<Object> checkTransPlanList(Map<String, BizExportOrderBaseImportVo> baseMap,
                                                  List<BizOrderTransPlanImportVo> transPlanList) {
        if (CollUtil.isEmpty(transPlanList)) {
            return null;
        }
        String errorMessage = ValidatorUtil.validateListFast(transPlanList);
        if (StringUtils.isNotBlank(errorMessage)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_ORDER_IMPORT_ERROR.getCode(), errorMessage);
        }

        // 判断运输方案信息是否关联到出口订单
        List<String> noExistsCodeList = transPlanList.stream()
                .map(BizOrderTransPlanImportVo::getCode).filter(code -> !baseMap.containsKey(code)).toList();
        if (CollUtil.isNotEmpty(noExistsCodeList)) {
            String msg = String.format(BusinessCenterErrorCode.BIZ_IMPORT_TRANS_PLAN_CODE_ERROR.getMessage(),
                    noExistsCodeList.get(0));
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_IMPORT_TRANS_PLAN_CODE_ERROR.getCode(), msg);
        }
        return null;
    }
}
