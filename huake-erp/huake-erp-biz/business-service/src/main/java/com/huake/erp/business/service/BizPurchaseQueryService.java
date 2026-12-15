package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.service.BpChargeUserService;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderFinance;
import com.huake.erp.business.entity.BizPurchaseOrderLogistics;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderTrade;
import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.entity.purchase.version.BizCostVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderBaseVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderFinanceVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderLogisticsVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderPaymentVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderTradeVersion;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.service.purchase.BizCostVersionService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderBaseVersionService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderChangeService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderFinanceVersionService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderLogisticsVersionService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderPaymentVersionService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderProductVersionService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderTradeVersionService;
import com.huake.erp.business.vo.req.BizPurchaseOrderReqVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderListVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderPageVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizSaleDirectShipmentsVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DoubleLongVO;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购订单信息业务层
 *
 * @author kimi
 * @since 2025-11-06
 **/
@Slf4j
@Service
public class BizPurchaseQueryService extends ServiceImpl<BizPurchaseOrderBaseMapper, BizPurchaseOrderBase> {
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizPurchaseOrderTradeService tradeService;
    @Resource
    private BizPurchaseOrderFinanceService financeService;
    @Resource
    private BizPurchaseOrderPaymentService paymentPlanService;
    @Resource
    private BizPurchaseOrderLogisticsService logisticsService;
    @Resource
    private BizLabelService bizLabelService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizCostService costService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizOrderTransPlanService transPlanService;
    @Resource
    private BpChargeUserService bpChargeUserService;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private BizPurchaseOrderBaseVersionService baseVersionService;
    @Resource
    private BizPurchaseOrderTradeVersionService tradeVersionService;
    @Resource
    private BizPurchaseOrderFinanceVersionService financeVersionService;
    @Resource
    private BizPurchaseOrderPaymentVersionService paymentVersionService;
    @Resource
    private BizPurchaseOrderLogisticsVersionService logisticsVersionService;
    @Resource
    private BizPurchaseOrderProductVersionService productVersionService;
    @Resource
    private BizCostVersionService costVersionService;
    @Resource
    private BizPurchaseOrderChangeService bizPurchaseOrderChangeService;

    /**
     * 校验采购订单是否存在
     *
     * @param orderId 采购订单ID
     * @return 采购订单信息
     */
    public BizPurchaseOrderBase checkAndGetOrder(Long orderId) {
        BizPurchaseOrderBase purchaseOrderBase = getById(orderId);
        if (Objects.isNull(purchaseOrderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PURCHASE_ORDER_NO_EXISTS);
        }
        return purchaseOrderBase;
    }

    private static void attachmentProcess(BizPurchaseOrderRespVo
                                                  orderRespVo, @NotNull List<BizFileResp> fileRespList) {
        Iterator<BizFileResp> iterator = fileRespList.iterator();
        while (iterator.hasNext()) {
            BizFileResp fileResp = iterator.next();
            if (Objects.equals(fileResp.getBizType(), FileBizTypeEnum.GENUINE_MARK.getBizType())) {
                orderRespVo.getOrderLogistics().setFrontMarkFilePath(fileResp);
                iterator.remove();
            } else if (Objects.equals(fileResp.getBizType(), FileBizTypeEnum.SIDE_MARK.getBizType())) {
                orderRespVo.getOrderLogistics().setSideMarkFilePath(fileResp);
                iterator.remove();
            }
        }
        orderRespVo.setFileResps(fileRespList);
    }

    private static void setData(BizPurchaseOrderReqVo orderReqVo) {
        if (ObjectUtil.isNotNull(orderReqVo.getEndTime())) {
            orderReqVo.setEndTime(DateUtil.endOfDay(orderReqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        orderReqVo.setUserId(user.getUserId());
        orderReqVo.setOrgId(user.getOrgId());
        orderReqVo.setNullChargeUser(CollUtil.isNotEmpty(orderReqVo.getChargeUserIdList())
                && orderReqVo.getChargeUserIdList().contains(NullDefaultConstants.NULL_LONG));
    }

    /**
     * 查询采购订单列表
     *
     * @param orderReqVo 查询条件对象
     * @return 采购订单列表
     */
    public BaseResult<Page<BizPurchaseOrderListVo>> getList(BizPurchaseOrderReqVo orderReqVo) {
        Page<BizPurchaseOrderListVo> page = new Page<>(orderReqVo.getPageNum(), orderReqVo.getPageSize());
        setData(orderReqVo);
        if (CollUtil.isEmpty(orderReqVo.getBillType()) || orderReqVo.getBillType().size() == 4) {
            page = baseMapper.findList(page, orderReqVo);
        } else {
            page = baseMapper.findListByBillType(page, orderReqVo);
        }

        List<BizPurchaseOrderListVo> records = page.getRecords();

        // 查询上游销售订单
        Set<Long> saleIds = records.stream().map(BizPurchaseOrderListVo::getSaleOrderId).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(saleIds)) {
            List<BizSaleDirectShipmentsVo> result = baseMapper.querySalesOrderDirectInfo(saleIds);
            Map<Long, Boolean> factoryDirectMap = result.stream()
                    .collect(Collectors.toMap(BizSaleDirectShipmentsVo::getId, BizSaleDirectShipmentsVo::getIsFactoryDirect, (k1, k2) -> k1));
            records.forEach(i -> {
                if (factoryDirectMap.containsKey(i.getSaleOrderId())) {
                    i.setIsFactoryDirect(factoryDirectMap.get(i.getSaleOrderId()));
                }
            });
        }
        // 采购订单ID集合
        List<Long> orderIds = new ArrayList<>(records.stream().map(BizPurchaseOrderListVo::getOrderId).filter(Objects::nonNull).toList());
        // 查询采购订单子单
        if (CollUtil.isNotEmpty(records) && CollUtil.isNotEmpty(orderIds)) {
            // 获取子单
            setTheSubOrderInfo(orderIds, records);
            // 设置工厂发货单对应快递单号信息
            setTheFactoryShippingOrderExpressInfo(orderIds, records);
            // 设置入库提醒单对应快递单号信息
            setTheInboundReminderOrderExpressInfo(orderIds, records);
            records.forEach(i -> {
                List<BizOrderTransPlan> transPlanList = i.getTransPlanList();
                if (CollUtil.isNotEmpty(transPlanList)) {
                    List<BizOrderTransPlan> newTransPlanList = transPlanList.stream().collect(Collectors.toMap(
                            BizOrderTransPlan::getTrackingNumber, obj -> obj, (v1, v2) -> v1)).values().stream().toList();
                    i.setTransPlanList(newTransPlanList);
                }
            });
        }
        // 设置协作人、创建人 名称信息
        setUserName(records);
        // 设置供货商分管人名称信息
        setSupplierChargeUserName(records);
        bizLabelService.setLabelByObjIds(records,
                BizPurchaseOrderListVo::getOrderId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
        return BaseResult.ofSuccess(page);
    }

    private void setTheInboundReminderOrderExpressInfo(List<Long> orderIds, List<BizPurchaseOrderListVo> records) {
        // 获取采购订单对应的入库提醒单
        List<DownListVo> inventoryReminders = baseMapper.queryInventoryReminderByOrderIds(orderIds);
        // 查询采购订单对应入库提醒单的运单号
        Map<Long, List<DownListVo>> logisticsNumMap = inventoryReminders.stream().filter(i -> Objects.nonNull(i.getValue()))
                .collect(Collectors.groupingBy(DownListVo::getId));
        records.forEach(i -> {
            List<DownListVo> logisticsNums = logisticsNumMap.get(i.getOrderId());
            List<BizOrderTransPlan> transPlanList = new ArrayList<>();
            if (CollUtil.isNotEmpty(logisticsNums)) {
                logisticsNums.forEach(j -> {
                    BizOrderTransPlan transPlan = new BizOrderTransPlan();
                    transPlan.setTrackingNumber(j.getValue());
                    transPlanList.add(transPlan);
                });
                i.getTransPlanList().addAll(transPlanList);
            }
            if (CollUtil.isNotEmpty(i.getSubOrderList())) {
                i.getSubOrderList().forEach(j -> {
                    List<DownListVo> subTransPlanCards = logisticsNumMap.get(j.getOrderId());
                    List<BizOrderTransPlan> subTransPlanList = new ArrayList<>();
                    if (CollUtil.isNotEmpty(subTransPlanCards)) {
                        subTransPlanCards.forEach(k -> {
                            BizOrderTransPlan transPlan = new BizOrderTransPlan();
                            transPlan.setTrackingNumber(k.getValue());
                            transPlanList.add(transPlan);
                        });
                        j.getTransPlanList().addAll(subTransPlanList);
                    }
                });
            }
        });
    }

    private void setTheFactoryShippingOrderExpressInfo(List<Long> orderIds, List<BizPurchaseOrderListVo> records) {
        // 获取采购订单对应的工厂发货单
        List<DoubleLongVO> factoryShipments = baseMapper.queryFactoryShipmentsByOrderIds(orderIds);
        Map<Long, List<DoubleLongVO>> firstIdMap = factoryShipments.stream().collect(Collectors.groupingBy(DoubleLongVO::getFirstId));
        // 查询采购订单对应工厂发货单中的运单号
        List<Long> factoryShipmentsIds = factoryShipments.stream().map(DoubleLongVO::getSecondId).toList();
        List<BizOrderTransPlanCard> transPlans = transPlanService.getTransPlanByBillId(factoryShipmentsIds);
        Map<Long, List<BizOrderTransPlanCard>> transPlansMap = transPlans.stream()
                .collect(Collectors.groupingBy(BizOrderTransPlanCard::getBillId));
        records.forEach(i -> {
            if (firstIdMap.containsKey(i.getOrderId())) {
                List<DoubleLongVO> billIds = firstIdMap.get(i.getOrderId());
                List<BizOrderTransPlan> transPlanList = new ArrayList<>();
                billIds.forEach(o -> {
                    List<BizOrderTransPlanCard> transPlanCards = transPlansMap.get(o.getSecondId());
                    if (CollUtil.isNotEmpty(transPlanCards)) {
                        transPlanCards.forEach(j -> {
                            if (CollUtil.isNotEmpty(j.getTransPlans())) {
                                transPlanList.addAll(j.getTransPlans());
                            }
                        });
                    }
                });
                i.getTransPlanList().addAll(transPlanList);
            }
            if (CollUtil.isNotEmpty(i.getSubOrderList())) {
                i.getSubOrderList().forEach(j -> {
                    if (firstIdMap.containsKey(j.getOrderId())) {
                        List<DoubleLongVO> billIds = firstIdMap.get(j.getOrderId());
                        List<BizOrderTransPlan> subTransPlanList = new ArrayList<>();
                        billIds.forEach(o -> {
                            List<BizOrderTransPlanCard> subTransPlanCards = transPlansMap.get(o.getSecondId());
                            if (CollUtil.isNotEmpty(subTransPlanCards)) {
                                subTransPlanCards.forEach(k -> {
                                    if (CollUtil.isNotEmpty(k.getTransPlans())) {
                                        subTransPlanList.addAll(k.getTransPlans());
                                    }
                                });
                                j.getTransPlanList().addAll(subTransPlanList);
                            }
                        });
                    }
                });
            }
        });
    }

    private void setTheSubOrderInfo(List<Long> orderIds, List<BizPurchaseOrderListVo> records) {
        List<BizPurchaseOrderPageVo> subOrderList = baseMapper.querySubOrderByParentOrderIds(orderIds);
        Map<Long, List<BizPurchaseOrderPageVo>> map = subOrderList.stream()
                .filter(v -> v.getOrderId() != null)
                .collect(Collectors.groupingBy(BizPurchaseOrderPageVo::getMasterOrderId));
        for (BizPurchaseOrderListVo e : records) {
            e.setSubOrderList(map.getOrDefault(e.getOrderId(), new ArrayList<>()));
            if (map.containsKey(e.getOrderId())) {
                List<BizPurchaseOrderPageVo> subOrder = map.get(e.getOrderId());
                List<Long> subOrderIds = subOrder.stream().map(BizPurchaseOrderPageVo::getOrderId).distinct().toList();
                orderIds.addAll(subOrderIds);
            }
        }
    }

    /**
     * 查询采购订单详细信息
     *
     * @param id 采购订单id
     * @return 采购订单详细信息
     */
    public BaseResult<BizPurchaseOrderRespVo> findById(Long id) {
        // 获取基本信息
        BizPurchaseOrderBase orderBase = checkAndGetOrder(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(orderBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PURCHASE_ORDER_NO_EXISTS);
        }
        orderBase.setFollowerName(userQueryService.getUserName(orderBase.getFollowerId()));
        // 构建响应对象
        BizPurchaseOrderRespVo orderRespVo = new BizPurchaseOrderRespVo();
        // 根据采购订单id获取相关产品
        List<BizPurchaseOrderProduct> orderProducts = getPurchaseOrderProducts(id);
        imgAlbumRelationService.setPdMainImgPathByPdIds(orderProducts,
                BizPurchaseOrderProduct::getPdId, "pdMainPath");
        bizLabelService.setLabelByObjIds(orderProducts,
                BizPurchaseOrderProduct::getId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        // 查询关联信息
        queryRelationInfo(id, orderRespVo);
        // 填充公共详情（附件、客户ID、子单、用户名称、标签）
        orderRespVo.setOrderBase(orderBase);
        orderRespVo.setOrderProducts(orderProducts);
        fillCommonDetail(id, orderBase, orderRespVo);
        return BaseResult.ofSuccess(orderRespVo);
    }

    /**
     * 查询采购订单详细信息（支持版本选择）
     * <p>传入版本号时查询版本表数据，产品全量查询（含图片和标签）；不传版本号时走原始逻辑</p>
     *
     * @param id      采购订单id
     * @param version 版本号字符串（如 "V1"、"V2"），为空时查原表
     * @return 采购订单详细信息
     */
    public BaseResult<BizPurchaseOrderRespVo> findByIdWithVersion(Long id, String version) {
        if (CharSequenceUtil.isBlank(version)) {
            return findById(id);
        }
        // 解析版本号，去掉 "V" 前缀
        String versionNum = version.toUpperCase().startsWith("V") ? version.substring(1) : version;
        // 通过 sourceOrderId 和 version 查找对应的变更单
        BizPurchaseOrderChange changeOrder = bizPurchaseOrderChangeService.getOne(
                new LambdaQueryWrapper<BizPurchaseOrderChange>()
                        .eq(BizPurchaseOrderChange::getSourceOrderId, id)
                        .eq(BizPurchaseOrderChange::getVersion, Integer.valueOf(versionNum))
                        .eq(BizPurchaseOrderChange::getOrgId, SecurityUtil.getUser().getOrgId())
                        .last("LIMIT 1"));
        if (changeOrder == null) {
            throw new ServiceException(BusinessCenterErrorCode.E39541);
        }
        // 变更单的 id 即为版本表中的 versionId
        Long versionId = changeOrder.getId();
        BizPurchaseOrderRespVo orderRespVo = findByVersionId(versionId);

        // 查询版本表全量产品（含图片和标签）
        List<BizPurchaseOrderProductVersion> productVersions =
                productVersionService.getBaseMapper().getAllProductsByVersionId(versionId);
        List<BizPurchaseOrderProduct> orderProducts = new ArrayList<>(productVersions);
        imgAlbumRelationService.setPdMainImgPathByPdIds(orderProducts,
                BizPurchaseOrderProduct::getPdId, "pdMainPath");
        bizLabelService.setLabelByObjIds(orderProducts,
                BizPurchaseOrderProduct::getId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        orderRespVo.setOrderProducts(orderProducts);
        return BaseResult.ofSuccess(orderRespVo);
    }

    /**
     * 根据版本ID查询版本详情（不含产品信息，产品信息是单独的接口）
     *
     * @param versionId 版本ID（对应 biz_purchase_order_base_version 的 version_id）
     * @return 版本详情
     */
    public BizPurchaseOrderRespVo findByVersionId(Long versionId) {
        // 获取基本信息
        BizPurchaseOrderBaseVersion orderBase = baseVersionService.getById(versionId);
        if (orderBase == null) {
            log.error("未找到对应的版本记录，versionId:{}", versionId);
            throw new ServiceException(BusinessCenterErrorCode.E39541);
        }
        orderBase.setFollowerName(userQueryService.getUserName(orderBase.getFollowerId()));
        // 构建响应对象
        BizPurchaseOrderRespVo orderRespVo = new BizPurchaseOrderRespVo();
        // 查询关联信息
        Long orderId = orderBase.getOrderId();
        queryVersionRelationInfo(versionId, orderId, orderRespVo);
        // 填充公共详情（附件、客户ID、子单、用户名称、标签）
        orderRespVo.setOrderBase(orderBase);
        fillCommonDetail(versionId, orderBase, orderRespVo);
        return orderRespVo;
    }

    /**
     * 根据版本ID分页查询版本产品列表（含产品图片和标签，关联快照表获取完整产品信息，按 skuPdCode 降序排列）
     *
     * @param versionId 版本ID
     * @param page      分页参数
     * @return 产品分页列表
     */
    public Page<BizPurchaseOrderProduct> findProductsByVersionId(Long versionId,
                                                                 Page<BizPurchaseOrderProductVersion> page) {
        // 分页查询版本产品列表（关联 SPU/SKU/包装快照表，获取完整的产品信息）
        Page<BizPurchaseOrderProductVersion> productPage =
                productVersionService.getBaseMapper().getProductsByVersionId(page, versionId);
        List<BizPurchaseOrderProductVersion> productVersions = productPage.getRecords();
        // 设置产品主图
        imgAlbumRelationService.setPdMainImgPathByPdIds(productVersions,
                BizPurchaseOrderProduct::getPdId, "pdMainPath");
        // 设置产品标签
        bizLabelService.setLabelByObjIds(productVersions,
                BizPurchaseOrderProduct::getId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        // 转换为父类分页结果
        Page<BizPurchaseOrderProduct> result = new Page<>();
        result.setCurrent(productPage.getCurrent());
        result.setSize(productPage.getSize());
        result.setTotal(productPage.getTotal());
        result.setRecords(new ArrayList<>(productVersions));
        return result;
    }

    /**
     * 根据版本ID查询全量版本产品列表（关联快照表获取完整产品信息，仅用于对比，不含图片和标签）
     *
     * @param versionId 版本ID
     * @return 全量产品列表
     */
    public List<BizPurchaseOrderProduct> findAllProductsByVersionId(Long versionId) {
        List<BizPurchaseOrderProductVersion> productVersions =
                productVersionService.getBaseMapper().getAllProductsByVersionId(versionId);
        return new ArrayList<>(productVersions);
    }

    /**
     * 根据版本ID查询全量版本产品列表（含产品图片和标签，关联快照表获取完整产品信息）
     *
     * @param versionId 版本ID
     * @return 全量产品列表（含图片和标签）
     */
    public List<BizPurchaseOrderProduct> findAllProductsByVersionIdWithDetails(Long versionId) {
        List<BizPurchaseOrderProductVersion> productVersions =
                productVersionService.getBaseMapper().getAllProductsByVersionId(versionId);
        // 设置产品主图
        imgAlbumRelationService.setPdMainImgPathByPdIds(productVersions,
                BizPurchaseOrderProduct::getPdId, "pdMainPath");
        // 设置产品标签
        bizLabelService.setLabelByObjIds(productVersions,
                BizPurchaseOrderProduct::getId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        return new ArrayList<>(productVersions);
    }

    /**
     * 填充公共详情信息（findById 和 findByVersionId 共用）
     * <p>包含：附件信息、客户ID、母单子单、创建人/协作人名称、订单标签</p>
     *
     * @param orderId     采购订单ID
     * @param orderBase   采购订单基本信息
     * @param orderRespVo 响应对象
     */
    private void fillCommonDetail(Long orderId, BizPurchaseOrderBase orderBase,
                                  BizPurchaseOrderRespVo orderRespVo) {
        // 获取附件信息
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByObjId(orderId);
        orderRespVo.setFileResps(fileRespList);
        if (CollUtil.isNotEmpty(fileRespList)) {
            attachmentProcess(orderRespVo, fileRespList);
        }
        orderBase.setCustomerId(getCustomerId(orderBase));
        // 如果是母单，则获取子单信息
        if (BizSourceBillTypeEnum.MERGE.getValue().equals(orderBase.getSaleOrderType())) {
            List<BizPurchaseOrderBase> subOrderBase = list(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .eq(BizPurchaseOrderBase::getMasterOrderId, orderId));
            orderRespVo.setSubOrderBase(subOrderBase);
        }
        // 设置创建人、协作人名称信息
        handlerUserName(orderRespVo);
        bizLabelService.setLabelByObjId(orderRespVo,
                orderId, BizLabelTypeEnum.ORDER_LABEL.getType(), "labels");
    }

    public List<BizPurchaseOrderProduct> getPurchaseOrderProducts(Long orderId) {
        return getPurchaseOrderProducts(Lists.newArrayList(orderId));
    }

    public List<BizPurchaseOrderProduct> getPurchaseSourceProducts(List<Long> orderIds) {
        return purchaseOrderProductService.getBaseMapper().getPurchaseSourceProducts(orderIds);
    }

    public List<BizPurchaseOrderProduct> getPurchaseOrderProducts(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return new ArrayList<>();
        }
        return purchaseOrderProductService.findProductByOrderIds(orderIds);
    }

    /**
     * 通过purchaseId查询采购订单 包括子单
     *
     * @param purchaseId 采购订单id
     * @return #{@link List<BizPurchaseOrderBase>}
     */
    public List<BizPurchaseOrderBase> getByOrderIdOrMasterOrderId(Long purchaseId) {
        LambdaQueryWrapper<BizPurchaseOrderBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizPurchaseOrderBase::getOrderId, purchaseId).or().eq(BizPurchaseOrderBase::getMasterOrderId, purchaseId);
        return list(wrapper);
    }

    private void queryRelationInfo(Long id, @NotNull BizPurchaseOrderRespVo orderRespVo) {
        // 获取费用信息
        List<BizCost> costListByBillId = costService.getCostListByBillId(id);
        orderRespVo.setBizCosts(costListByBillId);
        // 获取交易信息
        getTradeInfoResp(id, orderRespVo);
        // 获取财务信息
        getFinanceInfoResp(id, orderRespVo);
        // 获取付款计划
        List<BizPurchaseOrderPayment> orderPayments = paymentPlanService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizPurchaseOrderPayment>()
                        .eq(BizPurchaseOrderPayment::getPurchaseId, id));
        orderRespVo.setOrderPayments(orderPayments);
        // 获取物流信息
        getLogisticsInfoResp(id, orderRespVo);
    }

    private void queryVersionRelationInfo(Long versionId, Long orderId, BizPurchaseOrderRespVo orderRespVo) {
        // 获取费用信息
        List<BizCostVersion> costVersionList = costVersionService.list(
                new LambdaQueryWrapper<BizCostVersion>().eq(BizCostVersion::getVersionId, versionId));
        orderRespVo.setBizCosts(new ArrayList<>(costVersionList));
        // 获取交易信息
        getVersionTradeInfo(versionId, orderRespVo);
        // 获取财务信息
        getVersionFinanceInfo(versionId, orderRespVo);
        // 获取付款计划
        List<BizPurchaseOrderPaymentVersion> paymentVersions = paymentVersionService.list(
                new LambdaQueryWrapper<BizPurchaseOrderPaymentVersion>()
                        .eq(BizPurchaseOrderPaymentVersion::getVersionId, versionId));
        if (CollUtil.isNotEmpty(paymentVersions)) {
            orderRespVo.getOrderPayments().addAll(paymentVersions);
        }
        // 获取物流信息
        getVersionLogisticsInfo(versionId, orderRespVo);
    }

    private void getVersionTradeInfo(Long versionId, BizPurchaseOrderRespVo orderRespVo) {
        List<BizPurchaseOrderTradeVersion> tradeVersions = tradeVersionService.list(
                new LambdaQueryWrapper<BizPurchaseOrderTradeVersion>()
                        .eq(BizPurchaseOrderTradeVersion::getVersionId, versionId));
        BizPurchaseOrderTrade orderTrade;
        if (CollUtil.isEmpty(tradeVersions)) {
            orderTrade = new BizPurchaseOrderTrade();
        } else {
            orderTrade = tradeVersions.get(0);
        }
        orderRespVo.setOrderTrades(orderTrade);
    }

    private void getVersionFinanceInfo(Long versionId, BizPurchaseOrderRespVo orderRespVo) {
        List<BizPurchaseOrderFinanceVersion> financeVersions = financeVersionService.list(
                new LambdaQueryWrapper<BizPurchaseOrderFinanceVersion>()
                        .eq(BizPurchaseOrderFinanceVersion::getVersionId, versionId));
        BizPurchaseOrderFinance finance;
        if (CollUtil.isEmpty(financeVersions)) {
            finance = new BizPurchaseOrderFinance();
        } else {
            finance = financeVersions.get(0);
        }
        orderRespVo.setOrderFinance(finance);
    }

    private void getVersionLogisticsInfo(Long versionId, BizPurchaseOrderRespVo orderRespVo) {
        List<BizPurchaseOrderLogisticsVersion> logisticsVersions = logisticsVersionService.list(
                new LambdaQueryWrapper<BizPurchaseOrderLogisticsVersion>()
                        .eq(BizPurchaseOrderLogisticsVersion::getVersionId, versionId));
        BizPurchaseOrderLogistics logistics;
        if (CollUtil.isEmpty(logisticsVersions)) {
            logistics = new BizPurchaseOrderLogistics();
        } else {
            logistics = logisticsVersions.get(0);
        }
        orderRespVo.setOrderLogistics(logistics);
    }

    private void getLogisticsInfoResp(Long id, @NotNull BizPurchaseOrderRespVo orderRespVo) {
        List<BizPurchaseOrderLogistics> orderLogisticsList =
                logisticsService.list(new LambdaQueryWrapper<BizPurchaseOrderLogistics>()
                        .eq(BizPurchaseOrderLogistics::getPurchaseId, id));
        if (orderLogisticsList.size() > NumberConstants.ONE) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_LOGISTICS_INFO_EXCEPTION);
        }
        BizPurchaseOrderLogistics logistics;
        if (CollUtil.isEmpty(orderLogisticsList)) {
            logistics = new BizPurchaseOrderLogistics();
        } else {
            logistics = orderLogisticsList.get(0);
        }
        orderRespVo.setOrderLogistics(logistics);
    }

    private void getFinanceInfoResp(Long id, @NotNull BizPurchaseOrderRespVo orderRespVo) {
        List<BizPurchaseOrderFinance> orderFinances = financeService.list(new LambdaQueryWrapper<BizPurchaseOrderFinance>()
                .eq(BizPurchaseOrderFinance::getPurchaseId, id));
        if (orderFinances.size() > NumberConstants.ONE) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_FINANCE_INFO_EXCEPTION);
        }
        BizPurchaseOrderFinance finance;
        if (CollUtil.isEmpty(orderFinances)) {
            finance = new BizPurchaseOrderFinance();
        } else {
            finance = orderFinances.get(0);
        }
        orderRespVo.setOrderFinance(finance);
    }

    private void getTradeInfoResp(Long id, @NotNull BizPurchaseOrderRespVo orderRespVo) {
        List<BizPurchaseOrderTrade> orderTrades = tradeService.list(new LambdaQueryWrapper<BizPurchaseOrderTrade>()
                .eq(BizPurchaseOrderTrade::getPurchaseId, id));
        if (orderTrades.size() > NumberConstants.ONE) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_TRADE_INFO_EXCEPTION);
        }
        BizPurchaseOrderTrade orderTrade;
        if (CollUtil.isEmpty(orderTrades)) {
            orderTrade = new BizPurchaseOrderTrade();
        } else {
            orderTrade = orderTrades.get(0);
        }
        orderRespVo.setOrderTrades(orderTrade);
    }

    private Long getCustomerId(BizPurchaseOrderBase purchaseOrderBase) {
        Long customerId = null;
        if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            BizDomesticOrderBase saleOrder = domesticOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            customerId = saleOrder.getCustomerId();
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            BizExportOrderBase saleOrder = exportOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            customerId = saleOrder.getCustomerId();
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            BizGiveawayOrderBase saleOrder = giveawayOrderBaseService.getById(purchaseOrderBase.getSaleOrderId());
            customerId = saleOrder.getCustomerId();
        }
        return customerId;
    }

    public DownListVo getBpIdByOrderId(Long moduleId) {
        return getBaseMapper().getBpIdByOrderId(moduleId);
    }

    /**
     * 设置供货商分管人名称信息
     *
     * @param records 供货商信息
     */
    private void setSupplierChargeUserName(List<BizPurchaseOrderListVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> supplierIdList = records.stream().map(BizPurchaseOrderListVo::getSupplierId)
                .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(supplierIdList)) {
            return;
        }
        List<BpChargeUserRespVo> chargeUserList = bpChargeUserService.getChargeUserByObjIds(supplierIdList);
        Map<Long, String> chargeUserMap = chargeUserList.stream().collect(Collectors.groupingBy(BpChargeUserRespVo::getObjId,
                Collectors.mapping(BpChargeUserRespVo::getChargeUserName, Collectors.joining(","))));
        records.forEach(i -> i.setChargeUsers(chargeUserMap.getOrDefault(i.getSupplierId(), StringUtils.EMPTY)));
    }

    /**
     * 设置协作人、创建人名称信息
     *
     * @param records 供货商信息
     */
    private void setUserName(List<BizPurchaseOrderListVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Set<Long> userIdList = records.stream().map(BizPurchaseOrderListVo::getCreateBy)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        userIdList.addAll(records.stream()
                .map(BizPurchaseOrderListVo::getCooperationBy)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        userIdList.addAll(records.stream()
                .map(BizPurchaseOrderListVo::getFollowerId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));

        // 子单查询
        userIdList.addAll(records.stream().map(BizPurchaseOrderListVo::getSubOrderList)
                .filter(CollUtil::isNotEmpty).flatMap(List::stream)
                .map(BizPurchaseOrderPageVo::getCreateBy)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        userIdList.addAll(records.stream().map(BizPurchaseOrderListVo::getSubOrderList)
                .filter(CollUtil::isNotEmpty).flatMap(List::stream)
                .map(BizPurchaseOrderPageVo::getCooperationBy)
                .filter(Objects::nonNull).collect(Collectors.toSet()));
        userIdList.addAll(records.stream().map(BizPurchaseOrderListVo::getSubOrderList)
                .filter(CollUtil::isNotEmpty).flatMap(List::stream)
                .map(BizPurchaseOrderPageVo::getFollowerId)
                .filter(Objects::nonNull).collect(Collectors.toSet()));

        if (CollUtil.isEmpty(userIdList)) {
            return;
        }
        List<SysUser> sysUsers = userQueryService.listByIds(userIdList);
        Map<Long, String> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        for (BizPurchaseOrderListVo r : records) {
            r.setCooperationName(userMap.getOrDefault(r.getCooperationBy(), r.getCooperationName()));
            r.setCreateName(userMap.getOrDefault(r.getCreateBy(), r.getCreateName()));

            for (BizPurchaseOrderPageVo sub : r.getSubOrderList()) {
                sub.setCooperationName(userMap.getOrDefault(sub.getCooperationBy(), sub.getCooperationName()));
                sub.setCreateName(userMap.getOrDefault(sub.getCreateBy(), sub.getCreateName()));
            }

            // 实时设置 跟单员名称
            r.setFollowerName(userMap.getOrDefault(r.getFollowerId(), r.getFollowerName()));
        }
    }

    private void handlerUserName(BizPurchaseOrderRespVo orderRespVo) {
        BizPurchaseOrderBase orderBase = orderRespVo.getOrderBase();
        List<Long> list = Lists.newArrayList(orderBase.getCreateBy(), orderBase.getCooperationBy());
        List<BizPurchaseOrderBase> subPurchaseOrderBase = orderRespVo.getSubOrderBase();
        if (CollUtil.isNotEmpty(subPurchaseOrderBase)) {
            for (BizPurchaseOrderBase subOrderBase : subPurchaseOrderBase) {
                list.add(subOrderBase.getCreateBy());
                list.add(subOrderBase.getCooperationBy());
                list.add(subOrderBase.getFollowerId());
            }
        }
        // 设置创建人、协作人名称
        List<Long> userIdList = list.stream().distinct().toList();
        List<SysUser> sysUsers = userQueryService.listByIds(userIdList);
        Map<Long, String> userMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName));
        userMap.put(CommonConstants.SYSTEM_BY, i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
        orderBase.setCreateName(userMap.getOrDefault(orderBase.getCreateBy(), orderBase.getCreateName()));
        orderBase.setCooperationName(userMap.getOrDefault(orderBase.getCooperationBy(), orderBase.getCooperationName()));
        if (CollUtil.isNotEmpty(subPurchaseOrderBase)) {
            for (BizPurchaseOrderBase subOrderBase : subPurchaseOrderBase) {
                subOrderBase.setCreateName(userMap.getOrDefault(subOrderBase.getCreateBy(), subOrderBase.getCreateName()));
                subOrderBase.setCooperationName(userMap.getOrDefault(subOrderBase.getCooperationBy(), subOrderBase.getCooperationName()));
                subOrderBase.setFollowerName(userMap.getOrDefault(subOrderBase.getFollowerId(), subOrderBase.getFollowerName()));
            }
        }
    }

    /**
     * 付款申请单选单
     *
     * @param page  分页模型
     * @param reqVO 查询参数
     * @return 列表
     */
    public Page<FmsApplyBillSelectBillPageVO> choiceBill(Page<FmsApplyBillSelectBillPageVO> page,
                                                         FmsApplyBillSelectBillReqVO reqVO) {
        return baseMapper.choiceBill(page, reqVO);
    }

    /**
     * 根据销售订单ID列表查询采购订单
     *
     * @param saleOrderIds 销售订单ID列表
     * @return 采购订单列表
     */
    public List<BizPurchaseOrderBase> getPurchaseBySaleOrderIds(Collection<Long> saleOrderIds) {
        return list(new LambdaQueryWrapper<BizPurchaseOrderBase>().in(BizPurchaseOrderBase::getSaleOrderId, saleOrderIds));
    }

    /**
     * 根据销售订单ID查询采购订单
     *
     * @param saleOrderId 销售订单ID
     * @return 采购订单列表
     */
    public List<BizPurchaseOrderBase> getPurchaseBySaleOrderId(Long saleOrderId) {
        return getPurchaseBySaleOrderIds(Lists.newArrayList(saleOrderId));
    }

    /**
     * 根据上游单据id列表（供货计划单id）查询采购订单
     *
     * @param sourceOrderIds 上游单据id列表
     * @return 采购订单列表
     */
    public List<BizPurchaseOrderBase> getPurchaseBySourceOrderIds(Collection<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Lists.newArrayList();
        }
        return list(new LambdaQueryWrapper<BizPurchaseOrderBase>().in(BizPurchaseOrderBase::getSourceOrderId, sourceOrderIds));
    }

}
