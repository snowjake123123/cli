package com.huake.erp.business.service;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import java.util.function.Supplier;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.resp.BpChargeUserRespVo;
import com.huake.erp.business.dao.BizFactoryInvoiceOrderMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcel;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcelGroup;
import com.huake.erp.business.entity.BizFactoryInvoiceParcelGroupRelation;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.entity.BizGiveawayOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizFactoryInvoiceBatchEditReqVo;
import com.huake.erp.business.vo.req.BizFactoryInvoiceOrderPageReqVo;
import com.huake.erp.business.vo.req.BizFactoryInvoiceOrderSaveVo;
import com.huake.erp.business.vo.req.BizFactoryInvoiceUpdateParcelGroup;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceOrderDetailVo;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceOrderPageRespVo;
import com.huake.erp.business.vo.resp.purchase.BizFactoryInvoiceOrderAndProductVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.dao.WmsEntryPositionSelMapper;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsEntryProductService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 工厂发货单服务层
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Slf4j
@Service
public class BizFactoryInvoiceOrderService extends ServiceImpl<BizFactoryInvoiceOrderMapper, BizFactoryInvoiceOrder> {
    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;
    @Resource
    private WmsEntryPositionSelMapper entryPositionMapper;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizGiveawayOrderBaseService giveawayOrderBaseService;
    @Resource
    private BizFactoryInvoicePackingParcelGroupService packingParcelGroupService;
    @Resource
    private BizFactoryInvoiceParcelGroupRelationService packingParcelGroupRelationService;
    @Resource
    private BizFactoryInvoiceProductService factoryInvoiceProductService;
    @Resource
    private WmsEntryBaseService wmsEntryBaseService;
    @Resource
    private WmsEntryProductService wmsEntryProductService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserService userService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private I18nConverter i18nConverter;

    private static void buildPackingParcelAndRelation(List<BizFactoryInvoicePackingParcelGroup> packingParcelGroups,
                                                      List<BizFactoryInvoicePackingParcel> packingParcels,
                                                      Map<Long, List<BizFactoryInvoiceParcelGroupRelation>> relationMap,
                                                      BizFactoryInvoiceUpdateParcelGroup updateParcelGroup,
                                                      AtomicInteger atomicInteger) {
        // 全量包裹重新填充
        BizFactoryInvoicePackingParcelGroup packingParcel = new BizFactoryInvoicePackingParcelGroup();
        BeanUtil.copyProperties(updateParcelGroup, packingParcel);
        long parcelGroupId = IdWorker.getId();
        packingParcel.setParcelGroupId(parcelGroupId);
        if (ObjectUtil.isNotNull(packingParcel.getHeight()) && ObjectUtil.isNotNull(packingParcel.getWidth())
                && ObjectUtil.isNotNull(packingParcel.getLength())) {
            BigDecimal volume = packingParcel.getWidth().multiply(packingParcel.getLength())
                    .multiply(packingParcel.getHeight()).setScale(2, RoundingMode.HALF_DOWN);
            packingParcel.setVolume(volume);
        }

        packingParcelGroups.add(packingParcel);

        // 组装新包裹
        Integer parcelGroupCopyNum = updateParcelGroup.getParcelGroupCopyNum();
        for (int i = 0; i < parcelGroupCopyNum; i++) {
            BizFactoryInvoicePackingParcel parcel = new BizFactoryInvoicePackingParcel();
            parcel.setParcelGroupId(parcelGroupId);
            parcel.setParcelCode("包裹" + atomicInteger.incrementAndGet());
            packingParcels.add(parcel);
        }


        if (CollUtil.isNotEmpty(updateParcelGroup.getRelations())) {
            relationMap.put(packingParcel.getParcelGroupId(), updateParcelGroup.getRelations());
        }
    }

    /**
     * 分页查询工厂发货单列表
     *
     * @param reqVo 查询参数包装类
     * @return 工厂发货单列表
     */
    public BaseResult<Page<BizFactoryInvoiceOrderPageRespVo>> findList(BizFactoryInvoiceOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<BizFactoryInvoiceOrderPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setNullChargeUser(CollUtil.isNotEmpty(reqVo.getChargeUserIdList()) && reqVo.getChargeUserIdList().contains(NullDefaultConstants.NULL_LONG));
        Page<BizFactoryInvoiceOrderPageRespVo> iPage = baseMapper.findList(reqVo, page);
        List<BizFactoryInvoiceOrderPageRespVo> records = iPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> noticeIds = records.stream().map(BizFactoryInvoiceOrderPageRespVo::getNoticeId).distinct().toList();
            List<BizOrderTransPlanCard> transPlans = getTransPlans(noticeIds);
            Map<Long, List<BizOrderTransPlanCard>> transPlansMap = transPlans.stream()
                    .collect(Collectors.groupingBy(BizOrderTransPlanCard::getBillId));

            List<Long> supplierIds = records.stream().map(BizFactoryInvoiceOrderPageRespVo::getSupplierId).toList();
            Map<Long, List<BpChargeUserRespVo>> chargeUserMap = supplierArchivesService.querySupplierChargeUser(supplierIds);

            Locale locale = UserLocaleContextHolder.getLocale();
            records.forEach(i -> {
                i.setPurchaseTypeName(i18nConverter.convertConstant(PurchaseTypeEnum.getI18nKeyByValue(i.getPurchaseType()), locale));
                if (Objects.equals(i.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                    i.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                }
                List<BpChargeUserRespVo> userRespVos = chargeUserMap.get(i.getSupplierId());
                if (CollectionUtils.isNotEmpty(userRespVos)) {
                    i.setChargeUserNames(userRespVos.stream()
                            .map(BpChargeUserRespVo::getChargeUserName).collect(Collectors.joining(StringPool.COMMA)));
                }

                List<BizOrderTransPlanCard> transPlanCards = transPlansMap.get(i.getNoticeId());
                List<BizOrderTransPlan> transPlanList = new ArrayList<>();
                if (CollUtil.isNotEmpty(transPlanCards)) {
                    transPlanCards.forEach(j -> {
                        if (CollUtil.isNotEmpty(j.getTransPlans())) {
                            transPlanList.addAll(j.getTransPlans());
                        }
                    });
                    if (CollUtil.isNotEmpty(transPlanList)) {
                        List<BizOrderTransPlan> newTransPlanList = transPlanList.stream().collect(Collectors.toMap(
                                BizOrderTransPlan::getTrackingNumber,
                                obj -> obj,
                                (v1, v2) -> v1
                        )).values().stream().toList();
                        i.setTransPlanList(newTransPlanList);
                    } else {
                        i.setTransPlanList(new ArrayList<>());
                    }
                }
            });
        }
        return BaseResult.ofSuccess(page);
    }

    private void setData(BizFactoryInvoiceOrderPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeEnd())) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        if (ObjectUtil.isNotNull(reqVo.getCreateTimeStart())) {
            reqVo.setCreateTimeStart(DateUtil.beginOfDay(reqVo.getCreateTimeStart()));
        }
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    public BaseResult<List<SysUser>> creators(BizFactoryInvoiceOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.selectCreators(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (Objects.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }


    /**
     * 根据工厂发货单id分页获取相关产品信息列表
     *
     * @param noticeId 工厂发货单id
     * @param pageVO   分页参数
     * @return 产品信息列表
     */
    public BaseResult<Page<BizFactoryInvoiceProduct>> findProductByOrderId(Long noticeId, PageVO pageVO) {
        BizFactoryInvoiceOrder noticeOrder = baseMapper.selectById(noticeId);
        if (Objects.isNull(noticeOrder)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<BizFactoryInvoiceProduct> orderProducts = factoryInvoiceProductService.getProductByFactoryInvoiceIdWithImgPath(noticeId);
        for (BizFactoryInvoiceProduct orderProduct : orderProducts) {
            orderProduct.setSourceOrderId(noticeOrder.getSourceOrderId());
            orderProduct.setSourceOrderCode(noticeOrder.getSourceOrderCode());
        }
        return BaseResult.ofSuccess(PageUtil.getPage(orderProducts, pageVO.getPageNum(), pageVO.getPageSize()));
    }

    /**
     * 获取工厂发货单详情
     *
     * @param noticeId 工厂发货单id
     * @return 获取工厂发货单对象
     */
    public BaseResult<BizFactoryInvoiceOrderDetailVo> detail(Long noticeId) {
        BizFactoryInvoiceOrder noticeOrder = baseMapper.selectById(noticeId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (Objects.isNull(noticeOrder)
                || !Objects.equals(noticeOrder.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(noticeOrder.getSourceOrderId());
        if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            BizDomesticOrderBase saleOrder = domesticOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            noticeOrder.setCustomerId(saleOrder.getCustomerId());
            noticeOrder.setSaleId(saleOrder.getOrderId());
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            BizExportOrderBase saleOrder = exportOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            noticeOrder.setCustomerId(saleOrder.getCustomerId());
            noticeOrder.setSaleId(saleOrder.getId());
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            BizGiveawayOrderBase saleOrder = giveawayOrderBaseService.getById(purchaseOrderBase.getSaleOrderId());
            noticeOrder.setCustomerId(saleOrder.getCustomerId());
            noticeOrder.setSaleId(saleOrder.getOrderId());
        }
        Locale locale = UserLocaleContextHolder.getLocale();

        if (Objects.nonNull(noticeOrder.getCreateBy()) && !Objects.equals(noticeOrder.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            SysUser user = userService.getById(noticeOrder.getCreateBy());
            noticeOrder.setCreateName(user.getRealName());
        } else if (Objects.equals(noticeOrder.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            noticeOrder.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        }
        if (Objects.nonNull(noticeOrder.getCooperationBy()) && !Objects.equals(noticeOrder.getCooperationBy(), CommonConstants.ZERO_LONG)) {
            SysUser user = userService.getById(noticeOrder.getCooperationBy());
            noticeOrder.setCooperationName(user.getRealName());
        }
        if (Objects.nonNull(noticeOrder.getFollowerId())) {
            SysUser user = userService.getById(noticeOrder.getFollowerId());
            noticeOrder.setFollowerName(user.getRealName());
        }
        noticeOrder.setPurchaseTypeName(i18nConverter.convertConstant(PurchaseTypeEnum.getI18nKeyByValue(noticeOrder.getPurchaseType()), locale));
        BizFactoryInvoiceOrderDetailVo detailVo = new BizFactoryInvoiceOrderDetailVo();
        detailVo.setFactoryInvoiceOrder(noticeOrder);
        // 根据采购订单id获取相关产品
        List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.findProductByOrderIds(Lists.newArrayList(noticeOrder.getSourceOrderId()));
        if (CollUtil.isEmpty(purchaseOrderProducts)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PURCHASE_ORDER_PRODUCT_DATA_QUERY_FAILED);
        }
        Map<Long, BizPurchaseOrderProduct> purchaseOrderProductMap = purchaseOrderProducts.stream()
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getPdId, Function.identity(), (k1, k2) -> k1));
        List<BizFactoryInvoiceProduct> orderProducts = factoryInvoiceProductService.getProductByFactoryInvoiceIdWithImgPath(noticeId);
        List<BizFactoryInvoiceUpdateParcelGroup> parcels = baseMapper.findParcelByNoticeIdList(Collections.singletonList(noticeId));
        detailVo.setParcels(parcels);
        detailVo.setTransPlanCard(getTransPlan(noticeOrder));

        if (ObjectUtil.isNotEmpty(orderProducts)) {
            for (BizFactoryInvoiceProduct product : orderProducts) {
                BizPurchaseOrderProduct p = purchaseOrderProductMap.get(product.getPdId());
                if (Objects.nonNull(p)) {
                    BigDecimal actualInStorage = p.getActualInStorage();
                    if (ObjectUtil.isNull(actualInStorage)) {
                        actualInStorage = BigDecimal.ZERO;
                    }
                    product.setUnEntryNum(p.getPurchaseNum().subtract(actualInStorage));
                }
            }
        }
        detailVo.setOrderProducts(orderProducts);
        // 唛头
        detailVo.setMark(exportOrderBaseService.getMarkById(noticeOrder.getSaleId()));
        //  附件
        detailVo.setAttachments(fileRelatedSearchService.getFullFileByObjId(noticeId));
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 设置运输方案
     *
     * @param base 出运计划单基本信息
     * @return #{@link BizOrderTransPlan}
     */
    private BizOrderTransPlanCard getTransPlan(BizFactoryInvoiceOrder base) {
        //直发单且已生成直发出运计划单的，取出运计划单运输方案
        BizOrderTransPlanCard card = bizOrderTransPlanService.getTransPlanByBillId(base.getNoticeId());
        if (Objects.isNull(card)) {
            WmsOrderTrace saleOrder = wmsOrderTraceService.getSaleOrder(base.getNoticeId());
            if (Objects.nonNull(saleOrder)) {
                return bizOrderTransPlanService.getTransPlanByBillId(saleOrder.getOrderId());
            }
        }
        return card;
    }

    private List<BizOrderTransPlanCard> getTransPlans(List<Long> noticeIds) {
        //直发单且已生成直发出运计划单的，取出运计划单运输方案
        List<BizOrderTransPlanCard> cards = bizOrderTransPlanService.getTransPlanByBillId(noticeIds);
        if (CollUtil.isEmpty(cards)) {
            List<WmsOrderTrace> saleOrders = wmsOrderTraceService.getSaleOrder(noticeIds);
            if (CollUtil.isNotEmpty(saleOrders)) {
                List<Long> orderIds = saleOrders.stream().map(WmsOrderTrace::getOrderId).distinct().toList();
                return bizOrderTransPlanService.getTransPlanByBillId(orderIds);
            }
        }
        return cards;
    }


    /**
     * 保存工厂发货单
     *
     * @param orderSaveVo 实例对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#orderSaveVo.noticeId", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#orderSaveVo.noticeId")
    public BaseResult<BizFactoryInvoiceOrder> upsert(BizFactoryInvoiceOrderSaveVo orderSaveVo) {
        return upsertOrSubmit(orderSaveVo, false);
    }


    /**
     * 保存或提交工厂发货单
     *
     * @param orderSaveVo 实例对象
     * @param isSubmit    是否提交
     * @return 是否成功
     */
    private BaseResult<BizFactoryInvoiceOrder> upsertOrSubmit(BizFactoryInvoiceOrderSaveVo orderSaveVo, Boolean isSubmit) {
        Long purchaseId = orderSaveVo.getSourceOrderId();
        if (JHLongUtil.isNotNullOrZero(orderSaveVo.getNoticeId())) {
            BizFactoryInvoiceOrder original = getById(orderSaveVo.getNoticeId());
            if (original == null || !Objects.equals(original.getSourceOrderId(), purchaseId)) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
        }
        return withPurchaseSource(purchaseId, () -> saveUnderSourceLock(orderSaveVo, isSubmit));
    }

    /**
     * 取得关联销售订单的锁后，检查同一采购是否已有其他未完成工厂发货单，防止多个窗口同时保存重复单据。
     */
    private BaseResult<BizFactoryInvoiceOrder> saveUnderSourceLock(BizFactoryInvoiceOrderSaveVo orderSaveVo, Boolean isSubmit) {
        List<BizFactoryInvoiceOrder> siblings = list(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .eq(BizFactoryInvoiceOrder::getSourceOrderId, orderSaveVo.getSourceOrderId())
                .in(BizFactoryInvoiceOrder::getOrderStatus,
                        List.of(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue()))
                .ne(JHLongUtil.isNotNullOrZero(orderSaveVo.getNoticeId()), BizFactoryInvoiceOrder::getNoticeId, orderSaveVo.getNoticeId())
                .last("FOR UPDATE"));
        if (!siblings.isEmpty()) {
            throw new ServiceException(BusinessCenterErrorCode.PURCHASE_ORDER_WITH_UNPAID_FACTORY_DELIVERY_NOTES_CANNOT_BE_REGENERATED);
        }
        log.info("factory invoice upsertOrSubmit orderSaveVo:{} isSubmit:{}", orderSaveVo, isSubmit);
        BaseResult<BizFactoryInvoiceOrder> result = checkParam(orderSaveVo);
        if (!result.isSuccess()) {
            return BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        BizFactoryInvoiceOrder noticeOrder = result.getData();
        List<WmsEntryBase> entryBases = getEntryBaseByPurchaseId(noticeOrder.getSourceOrderId());
        if (CollUtil.isEmpty(entryBases)) {
            throw new ServiceException(BusinessCenterErrorCode.E39419);
        }
        if (Objects.equals(orderSaveVo.getSaveFlag(), NumberConstants.INTEGER_ZERO)
                && entryBases.stream().noneMatch(e -> Objects.equals(e.getInspectionStatus(), WmsInspectionStatusEnum.NO_INSPECTION.getValue())
                || Objects.equals(e.getInspectionStatus(), WmsInspectionStatusEnum.EMPTY.getValue()))) {
            throw new ServiceException(BusinessCenterErrorCode.E39420);
        }
        List<BizFactoryInvoiceProduct> products = orderSaveVo.getProducts();
        BigDecimal reduce = products.stream().map(BizFactoryInvoiceProduct::getExpectNum).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (reduce.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(BusinessCenterErrorCode.E39421);
        }
        Integer orderStatus = BizOrderStatusEnum.UN_COMPLETED.getValue();
        noticeOrder.setOrgId(SecurityUtil.getUser().getOrgId());
        if (Boolean.TRUE.equals(isSubmit)) {
            orderStatus = BizOrderStatusEnum.EXECUTE.getValue();
        }
        if (Objects.isNull(noticeOrder.getCooperationBy())) {
            noticeOrder.setCooperationBy(NumberConstants.LONG_ZERO);
        }
        boolean isNewOrder = BizCommonCheckUtils.isNewOrder(noticeOrder.getNoticeId());
        if (isNewOrder) {
            noticeOrder.setNoticeId(IdWorker.getId());
            noticeOrder.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        }

        if (isNewOrder || StrUtil.isEmpty(noticeOrder.getOrderCode())) {
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(
                    SysRuleBillCodeEnum.FACTORY_INVOICE,
                    BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET,
                    noticeOrder.getNoticeId(),
                    noticeOrder.getOrderCode(),
                    noticeOrder.getOrgId(),
                    noticeOrder.getTenantId()
            );
            noticeOrder.setOrderCode(sysCodeRuleBillService.getCodeAndValidRepeatSimple(paramVo));
        }
        noticeOrder.setOrderStatus(orderStatus);

        saveOrUpdate(noticeOrder);

        if (NumberUtil.equals(orderSaveVo.getSaveFlag(), NumberConstants.INTEGER_ZERO)) {
            wmsOrderTraceService.insert(BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET,
                    noticeOrder.getNoticeId(),
                    noticeOrder.getOrderCode(),
                    noticeOrder.getSourceOrderId());
        }
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(noticeOrder.getNoticeId(),
                noticeOrder.getOrderCode(), orderSaveVo.getWmsOrderRemark());

        // save or update direct plan
        factoryDirectPlanManageHandler(orderSaveVo, noticeOrder, isSubmit);


        products.forEach(product -> {
            product.setNoticeId(noticeOrder.getNoticeId());
            product.setTenantId(noticeOrder.getTenantId());
        });
        //更新产品信息
        factoryInvoiceProductService.saveOrUpdateBatch(products);

        //修改包裹信息
        Map<Long, List<BizFactoryInvoiceParcelGroupRelation>> relationMap = updateParcelInfos(products, orderSaveVo.getParcels());
        //更新商品与包裹的关联关系
        packingParcelGroupRelationService.resetRelations(relationMap, products);
        //直发数据入库单处理
        WmsEntryBase entryBase = selectFactoryEntry(entryBases, noticeOrder.getNoticeId());
        checkSelectedEntryBudget(entryBase.getEntryId(), products);
        entryBase.setIsFactoryDirect(Boolean.TRUE);
        entryBase.setNoticeId(noticeOrder.getNoticeId());
        entryBase.setInspectionStatus(WmsInspectionStatusEnum.EMPTY.getValue());
        SimpleUserInfo originSimpleUser = SecurityUtil.getOriginSimpleUser();
        entryBase.setPreparedBy(originSimpleUser.getUserId());
        entryBase.setPreparedName(originSimpleUser.getRealName());
        // 查询内置（页面不显示）的工厂直发仓库 工厂发货单如果选择了工厂直发后 变更入库单仓库为直发仓库
        SysWarehouse directWarehouse = warehouseService.getFactoryDirectWarehouse(noticeOrder.getOrgId());
        if (Objects.nonNull(directWarehouse)) {
            entryBase.setWarehouseId(directWarehouse.getWarehouseId());
            entryBase.setWarehouseName(directWarehouse.getWarehouseName());
        }
        wmsEntryBaseService.updateById(entryBase);
        //附件信息
        sysFileService.updateFileRelated(orderSaveVo.getFileReq(), noticeOrder.getNoticeId());
        return BaseResult.ofSuccess(noticeOrder);
    }


    /**
     * 工厂直发可入库数量：采购订单产品维度 订单量-已入库量（不小于0，同sku多行合并）
     *
     * @param purchaseId 采购订单id
     * @return skuPdId -> 可入库数量
     */
    private Map<Long, BigDecimal> getFactoryDirectCanEntryNum(Long purchaseId) {
        List<Long> entryIds = getEntryBaseByPurchaseId(purchaseId).stream().map(WmsEntryBase::getEntryId).toList();
        if (entryIds.isEmpty()) {
            return Map.of();
        }
        List<WmsEntryProduct> products = wmsEntryProductService.getBaseMapper().getCurrentProductListByEntryIds(entryIds);
        Map<Long, BigDecimal> result = new HashMap<>();
        for (WmsEntryProduct product : products) {
            BigDecimal budget = Objects.requireNonNullElse(product.getNeedFreezeNum(), BigDecimal.ZERO)
                    .min(Objects.requireNonNullElse(product.getUnEntryCount(), BigDecimal.ZERO));
            if (budget.signum() < 0) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, product.getId(), "待入销售预算为负");
            }
            result.merge(product.getSkuPdId(), budget, BigDecimal::add);
        }
        return result;
    }

    private List<WmsEntryBase> getEntryBaseByPurchaseId(Long purchaseId) {
        return wmsEntryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                .eq(WmsEntryBase::getSourceBillId, purchaseId)
                .eq(WmsEntryBase::getSourceBillType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())
                .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(WmsEntryBase::getEntryType, WmsEntryTypeEnum.NORM.getEntryType())
                .orderByAsc(WmsEntryBase::getEntryId).last("FOR UPDATE"));
    }


    private void factoryDirectProductNumCheck(BizFactoryInvoiceOrderSaveVo saveVo) {
        List<BizPurchaseOrderProduct> purchaseOrderProductList = purchaseOrderProductService
                .findProductByOrderIds(CollUtil.toList(saveVo.getSourceOrderId()));
        if (CollUtil.isEmpty(purchaseOrderProductList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39422);
        }
        Map<Long, List<BizPurchaseOrderProduct>> bySku = purchaseOrderProductList.stream()
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getSkuPdId));
        Map<Long, BigDecimal> budget = getFactoryDirectCanEntryNum(saveVo.getSourceOrderId());
        Set<Long> used = new HashSet<>();
        for (BizFactoryInvoiceProduct product : saveVo.getProducts()) {
            List<BizPurchaseOrderProduct> matches = bySku.getOrDefault(product.getSkuPdId(), List.of());
            if (matches.size() != 1 || !used.add(product.getSkuPdId())) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, product.getSkuPdId(), "采购内SKU来源不唯一");
            }
            BigDecimal expected = product.getExpectNum();
            BigDecimal available = budget.getOrDefault(product.getSkuPdId(), BigDecimal.ZERO);
            if (expected == null || expected.signum() < 0 || expected.compareTo(available) > 0) {
                throw new ServiceException(available.signum() <= 0
                        ? BusinessCenterErrorCode.SALE_CHANGE_FACTORY_NO_REMAINING_QUANTITY
                        : BusinessCenterErrorCode.SALE_CHANGE_FACTORY_QUANTITY_EXCEEDS_BUDGET,
                        product.getSkuPdCode(), available, expected);
            }
        }
    }

    private Map<Long, List<BizFactoryInvoiceParcelGroupRelation>> updateParcelInfos(List<BizFactoryInvoiceProduct> products,
                                                                                    List<BizFactoryInvoiceUpdateParcelGroup> updateParcelGroups) {

        // 新数据构建包裹组、包裹信息
        List<BizFactoryInvoicePackingParcelGroup> packingParcelGroups = new ArrayList<>();
        List<BizFactoryInvoicePackingParcel> packingParcels = new ArrayList<>();
        Map<Long, List<BizFactoryInvoiceParcelGroupRelation>> relationMap = new HashMap<>();
        if (CollUtil.isNotEmpty(updateParcelGroups)) {
            List<BizFactoryInvoiceUpdateParcelGroup> parcelGroups = updateParcelGroups.stream()
                    .sorted(Comparator.comparingInt(BizFactoryInvoiceUpdateParcelGroup::getSort))
                    .toList();
            AtomicInteger atomicInteger = new AtomicInteger(0);
            for (BizFactoryInvoiceUpdateParcelGroup updateParcelGroup : parcelGroups) {
                buildPackingParcelAndRelation(packingParcelGroups, packingParcels, relationMap, updateParcelGroup, atomicInteger);
            }
        }

        packingParcelGroupService.resetParcelGroupAndParcels(products, packingParcelGroups, packingParcels);

        return relationMap;
    }

    private void factoryDirectPlanManageHandler(BizFactoryInvoiceOrderSaveVo saveVo, BizFactoryInvoiceOrder noticeOrder, Boolean isSubmit) {
        // 运输方案
        BizOrderTransPlanCard transPlanCard = saveVo.getTransPlanCard();
        if (Objects.isNull(transPlanCard)) {
            return;
        }
        if (isSubmit) {
            transPlanCard.setIsSaleOrderModifiable(Boolean.FALSE);
        }
        BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(noticeOrder.getSourceOrderId());
        Long currencyTypeId = null;
        String currencyType = null;
        if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            BizDomesticOrderBase bizDomesticOrderBase = domesticOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            currencyTypeId = bizDomesticOrderBase.getCurrencyTypeId();
            currencyType = bizDomesticOrderBase.getCurrencyType();
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            BizExportOrderBase bizExportOrderBase = exportOrderBaseService.checkAndGetOrder(purchaseOrderBase.getSaleOrderId());
            currencyTypeId = bizExportOrderBase.getCurrencyId();
            currencyType = bizExportOrderBase.getCurrencyName();
        } else if (Objects.equals(purchaseOrderBase.getSaleOrderType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue())) {
            BizGiveawayOrderBase bizGiveawayOrderBase = giveawayOrderBaseService.getById(purchaseOrderBase.getSaleOrderId());
            currencyTypeId = bizGiveawayOrderBase.getCurrencyTypeId();
            currencyType = bizGiveawayOrderBase.getCurrencyType();
        }
        noticeOrder.setPurchaseType(purchaseOrderBase.getPurchaseType());
        transPlanCard.setBillId(noticeOrder.getNoticeId());
        transPlanCard.setBillType(BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
        transPlanCard.setBillCode(noticeOrder.getOrderCode());
        transPlanAddCurrencyInfo(transPlanCard, currencyTypeId, currencyType);
        bizOrderTransPlanService.transPlanManage(transPlanCard);
    }

    public void transPlanAddCurrencyInfo(BizOrderTransPlanCard transPlanCard,
                                         Long currencyTypeId, String currencyTypeName) {
        if (CollUtil.isNotEmpty(transPlanCard.getTransPlans())) {
            for (BizOrderTransPlan addTransPlan : transPlanCard.getTransPlans()) {
                addTransPlan.setCurrencyId(currencyTypeId);
                addTransPlan.setCurrencyName(currencyTypeName);
            }
        }
    }

    private BaseResult<BizFactoryInvoiceOrder> checkParam(BizFactoryInvoiceOrderSaveVo saveVo) {
        if (Objects.nonNull(saveVo.getFollowerId())) {
            SysUser user = userService.getById(saveVo.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        try {
            // 校验采购订单是否存在
            BizPurchaseOrderBase purchaseOrderBase = purchaseQueryService.checkAndGetOrder(saveVo.getSourceOrderId());
            saveVo.setPurchaseType(purchaseOrderBase.getPurchaseType());
        } catch (Exception e) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ASSOCIATED_PURCHASE_ORDER_NOT_FOUND);
        }
        // 工厂直发产品数量校验
        factoryDirectProductNumCheck(saveVo);
        BizFactoryInvoiceOrder noticeOrder = buildEntity(saveVo);
        if (ObjectUtil.isNull(noticeOrder)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 校验单据是否可以被修改
        List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.NONE_COMMIT.getCode(), PcsFlowStateEnum.REJECTED.getCode());
        List<Integer> orderStatusList = Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.UN_COMPLETED.getValue());
        if (!flowStateList.contains(noticeOrder.getFlowState()) || !orderStatusList.contains(noticeOrder.getOrderStatus())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_INVOICE_ERROR_STATUS_FOUND);
        }
        return BaseResult.ofSuccess(noticeOrder);
    }

    private BizFactoryInvoiceOrder buildEntity(BizFactoryInvoiceOrderSaveVo saveVo) {
        if (NumberUtil.equals(saveVo.getSaveFlag(), NumberConstants.INTEGER_ZERO)) {
            BizFactoryInvoiceOrder noticeOrder = new BizFactoryInvoiceOrder();
            BeanUtil.copyProperties(saveVo, noticeOrder);
            noticeOrder.setOrderStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
            noticeOrder.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
            return noticeOrder;
        } else {
            //修改
            BizFactoryInvoiceOrder noticeOrder = baseMapper.selectById(saveVo.getNoticeId());
            if (ObjectUtil.isNull(noticeOrder)) {
                return null;
            }
            return buildParam(noticeOrder, saveVo);
        }
    }

    private BizFactoryInvoiceOrder buildParam(BizFactoryInvoiceOrder noticeOrder, BizFactoryInvoiceOrderSaveVo saveVo) {
        noticeOrder.setExpectArrivalTime(saveVo.getExpectArrivalTime());
        noticeOrder.setRemark(saveVo.getRemark());
        noticeOrder.setOrgId(SecurityUtil.getUser().getOrgId());
        noticeOrder.setPreparedBy(saveVo.getPreparedBy());
        noticeOrder.setCooperationBy(saveVo.getCooperationBy());
        noticeOrder.setFollowerId(saveVo.getFollowerId());
        noticeOrder.setPreparedName(saveVo.getPreparedName());
        noticeOrder.setInstanceId(saveVo.getInstanceId());
        return noticeOrder;
    }

    /**
     * 提交工厂发货单(只能单个提交)
     *
     * @param orderSaveVo 提交入参对象
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#orderSaveVo.noticeId", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#orderSaveVo.noticeId")
    public BaseResult<BizFactoryInvoiceOrder> submit(BizFactoryInvoiceOrderSaveVo orderSaveVo) {
        RecordTimeUtil.task("factory invoice submit");
        // 1. 保存工厂发货单和关联的直发入库草稿。
        RecordTimeUtil.start("upsertOrSubmit");
        BaseResult<BizFactoryInvoiceOrder> baseResult = upsertOrSubmit(orderSaveVo, true);
        RecordTimeUtil.stop();
        if (!baseResult.isSuccess()) {
            return baseResult;
        }
        // 2. 核对并更新直发入库明细。
        BizFactoryInvoiceOrder factoryInvoiceOrder = baseResult.getData();
        RecordTimeUtil.start("getEntryBaseByPurchaseId");
        List<WmsEntryBase> entryBases = getEntryBaseByPurchaseId(orderSaveVo.getSourceOrderId());
        RecordTimeUtil.stop();
        if (CollUtil.isEmpty(entryBases)) {
            throw new ServiceException(BusinessCenterErrorCode.E39419);
        }
        //直发数据入库单处理
        WmsEntryBase entryBase = selectFactoryEntry(entryBases, factoryInvoiceOrder.getNoticeId());
        RecordTimeUtil.start("entryProduct && factoryInvoiceProduct");
        List<WmsEntryProduct> entryProducts = wmsEntryProductService.getProductByOrderId(entryBase.getEntryId(), true);
        List<BizFactoryInvoiceProduct> orderProducts = factoryInvoiceProductService.getProductByFactoryInvoiceId(factoryInvoiceOrder.getNoticeId());
        RecordTimeUtil.stop();
        // FI明细同sku可能多行，预期入库量按sku汇总
        Map<Long, BigDecimal> numMap = orderProducts.stream().filter(p -> Objects.nonNull(p.getSkuPdId()))
                .collect(Collectors.toMap(BizFactoryInvoiceProduct::getSkuPdId,
                        p -> Objects.requireNonNullElse(p.getExpectNum(), BigDecimal.ZERO), BigDecimal::add));
        // 工厂直发超量发货：入库单入库数量不能超过原订单数量（订单量-已入库量），超发部分仅记录在工厂发货单上
        Map<Long, BigDecimal> canEntryNumMap = getFactoryDirectCanEntryNum(orderSaveVo.getSourceOrderId());
        entryProducts.forEach(entryProduct -> {
            BigDecimal num = numMap.getOrDefault(entryProduct.getSkuPdId(), BigDecimal.ZERO);
            // 消耗式余量：同一skuPdId的多行入库明细共享"订单量-已入库量"总上限，逐行扣减
            BigDecimal canEntryNum = canEntryNumMap.getOrDefault(entryProduct.getSkuPdId(), BigDecimal.ZERO);
            BigDecimal entryNum = num.compareTo(canEntryNum) > 0 ? canEntryNum : num;
            canEntryNumMap.put(entryProduct.getSkuPdId(), canEntryNum.subtract(entryNum));
            entryProduct.setArrivalCount(entryNum);
            entryProduct.setQualifiedNum(entryNum);
            entryProduct.setWarehouseEntryCount(entryNum);
            entryProduct.setInspectionResult(WmsInspectionResultEnum.ALL_QUALIFIED.getValue());
        });
        RecordTimeUtil.start("updateBatchById");
        wmsEntryProductService.updateBatchById(entryProducts);
        RecordTimeUtil.stop();

        // 3. 有审批模板时先写入审批中，供流程启动时的同步通过或驳回回调校验。
        Long modelId = factoryInvoiceOrder.getInstanceId();
        if (JHLongUtil.isNotNullOrZero(modelId) && modelId > 0L) {
            boolean updated = update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                    .eq(BizFactoryInvoiceOrder::getNoticeId, factoryInvoiceOrder.getNoticeId())
                    .eq(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .eq(BizFactoryInvoiceOrder::getFlowState, factoryInvoiceOrder.getFlowState())
                    .set(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.PENDING.getCode()));
            if (!updated) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_INVOICE_ERROR_STATUS_FOUND);
            }
        }
        processOperation.createProcess(getPcsSubmitParam(modelId, factoryInvoiceOrder.getNoticeId(),
                        factoryInvoiceOrder.getOrderCode(), factoryInvoiceOrder))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizFactoryInvoiceOrder::getFlowState)
                .start();

        log.debug("工厂发货单提交处理完成，noticeId={}, modelId={}", factoryInvoiceOrder.getNoticeId(), modelId);
        RecordTimeUtil.printAndClear();

        return BaseResult.ofSuccess();
    }

    /**
     * 取消提交工厂发货单
     *
     * @param noticeId 工厂发货单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#noticeId", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#noticeId")
    public BaseResult<Object> cancelSubmit(Long noticeId) {
        BizFactoryInvoiceOrder original = getById(noticeId);
        if (original == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        return withPurchaseSource(original.getSourceOrderId(), () -> cancelSubmitUnderSourceLock(noticeId));
    }

    /**
     * 取得关联销售订单的锁后处理工厂发货单状态；数据库当前状态不符时不继续执行。
     */
    private BaseResult<Object> cancelSubmitUnderSourceLock(Long noticeId) {
        BizFactoryInvoiceOrder factoryInvoiceOrder = getOne(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .eq(BizFactoryInvoiceOrder::getNoticeId, noticeId).last("FOR UPDATE"));
        if (Objects.isNull(factoryInvoiceOrder)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        if (!Objects.equals(factoryInvoiceOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                || !Objects.equals(factoryInvoiceOrder.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        BaseResult<Object> cancel = processOperation.cancel(noticeId);
        if (!cancel.isSuccess()) {
            return cancel;
        }

        LambdaUpdateWrapper<BizFactoryInvoiceOrder> updateWrapper = new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .set(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizFactoryInvoiceOrder::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(BizFactoryInvoiceOrder::getUpdateTime, new Date())
                .eq(BizFactoryInvoiceOrder::getNoticeId, noticeId)
                .eq(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.PENDING.getCode());
        if (!update(updateWrapper)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 工厂发货单审核拒绝
     *
     * @param noticeId 工厂发货单id
     * @return 是否成功
     */
    @CancelOrderOperateCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#noticeId", statusColumn = "order_status")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejected(Long noticeId) {
        BizFactoryInvoiceOrder original = getById(noticeId);
        if (original == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        return withPurchaseSource(original.getSourceOrderId(), () -> rejectedUnderSourceLock(noticeId));
    }

    /**
     * 取得关联销售订单的锁后处理工厂发货单状态；数据库当前状态不符时不继续执行。
     */
    private PcsBizEventResult rejectedUnderSourceLock(Long noticeId) {
        BizFactoryInvoiceOrder factoryInvoiceOrder = getOne(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .eq(BizFactoryInvoiceOrder::getNoticeId, noticeId).last("FOR UPDATE"));
        if (ObjectUtil.isNull(factoryInvoiceOrder)) {
            return PcsBizEventResult.fail(BusinessCenterErrorCode.E39488);
        }

        if (!Objects.equals(factoryInvoiceOrder.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                || !Objects.equals(factoryInvoiceOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return PcsBizEventResult.success();
        }
        update(new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .eq(BizFactoryInvoiceOrder::getNoticeId, noticeId)
                .eq(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.REJECTED.getCode()));
        return PcsBizEventResult.success();
    }

    /**
     * 审批通过
     *
     * @param noticeId 工厂发货单id
     * @return 是否成功
     */
    @CancelOrderOperateCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#noticeId", statusColumn = "order_status")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long noticeId) {
        BizFactoryInvoiceOrder original = getById(noticeId);
        if (original == null) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (Objects.equals(original.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return PcsBizEventResult.success();
        }
        return withPurchaseSource(original.getSourceOrderId(), () -> approvedUnderSourceLock(noticeId));
    }

    /**
     * 取得关联销售订单的锁后处理工厂发货单状态；数据库当前状态不符时不继续执行。
     */
    private PcsBizEventResult approvedUnderSourceLock(Long noticeId) {
        BizFactoryInvoiceOrder factoryInvoiceOrder = getOne(new LambdaQueryWrapper<BizFactoryInvoiceOrder>()
                .eq(BizFactoryInvoiceOrder::getNoticeId, noticeId).last("FOR UPDATE"));
        if (ObjectUtil.isNull(factoryInvoiceOrder)) {
            return PcsBizEventResult.fail(BusinessCenterErrorCode.E39488);
        }
        if (Objects.equals(factoryInvoiceOrder.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            return PcsBizEventResult.success();
        }
        // 免审同步回调发生在流程状态写回前，此时仍为未提交或驳回重提状态。
        boolean autoApproval = factoryInvoiceOrder.getInstanceId() != null && factoryInvoiceOrder.getInstanceId() <= 0L
                && (Objects.equals(factoryInvoiceOrder.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode())
                || Objects.equals(factoryInvoiceOrder.getFlowState(), PcsFlowStateEnum.REJECTED.getCode()));
        if (!Objects.equals(factoryInvoiceOrder.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                || (!Objects.equals(factoryInvoiceOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode()) && !autoApproval)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INVOICE_ERROR_STATUS_FOUND);
        }
        // 审批通过前重新检查所绑定入库草稿当前可直发数量，不能沿用保存或提交时的旧数量。
        List<WmsEntryBase> entryBases = getEntryBaseByPurchaseId(factoryInvoiceOrder.getSourceOrderId());
        WmsEntryBase entryBase = selectFactoryEntry(entryBases, noticeId);
        List<BizFactoryInvoiceProduct> factoryProducts = factoryInvoiceProductService.list(
                new LambdaQueryWrapper<BizFactoryInvoiceProduct>().eq(BizFactoryInvoiceProduct::getNoticeId, noticeId));
        checkSelectedEntryBudget(entryBase.getEntryId(), factoryProducts);
        // 更新当前单据审批状态
        LambdaUpdateWrapper<BizFactoryInvoiceOrder> updateWrapper = new LambdaUpdateWrapper<BizFactoryInvoiceOrder>()
                .eq(BizFactoryInvoiceOrder::getNoticeId, noticeId)
                .eq(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .eq(BizFactoryInvoiceOrder::getFlowState, factoryInvoiceOrder.getFlowState())
                .set(BizFactoryInvoiceOrder::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizFactoryInvoiceOrder::getFlowState, PcsFlowStateEnum.AGREED.getCode());
        if (!update(updateWrapper)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_INVOICE_ERROR_STATUS_FOUND);
        }

        // 按刚核对的工厂发货单与入库单绑定关系办理直发入库。
        RecordTimeUtil.start("entryProduct && factoryInvoiceProduct");
        List<WmsEntryProduct> entryProducts = wmsEntryProductService.getProductByOrderId(entryBase.getEntryId(), true);
        // 自动提交入库单
        wmsEntryBaseService.factorySubmit(entryBase, entryProducts, factoryInvoiceOrder);
        RecordTimeUtil.stop();
        return PcsBizEventResult.success();
    }


    /**
     * 清理过期数据
     */
//    public void expireOrderClear() {
//        //获取已过期和已完成状态的采购订单
//        List<BizPurchaseOrderBase> purchaseOrderList = purchaseQueryService.getBaseMapper()
//                .selectList(new LambdaQueryWrapper<BizPurchaseOrderBase>()
//                        .in(BizPurchaseOrderBase::getOrderStatus,
//                                CollUtil.newArrayList(BizOrderStatusEnum.COMPLETED.getValue(),
//                                        BizOrderStatusEnum.CANCELLED.getValue())));
//        //获取过期180的采购订单id
//        List<Long> purchaseOrderIds = purchaseOrderList.stream()
//                .filter(item ->
//                        DateUtil.compare(DateUtil.offsetDay(item.getUpdateTime(), PERIOD_REMOVE), new Date()) >= 0)
//                .map(BizPurchaseOrderBase::getOrderId).toList();
//        //物理删除
//        baseMapper.physicalDelete(purchaseOrderIds);
//
//        //删除溯源记录
//        wmsOrderTraceService.delete(purchaseOrderIds);
//        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(purchaseOrderIds, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
//    }


    /**
     * 删除工厂发货单
     *
     * @param ids 工厂发货单ids
     * @return #{@link BaseResult}
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#ids", statusColumn = "order_status")
    @OperationPermissionCheck(objClass = BizFactoryInvoiceOrder.class, ids = "#ids")
    public BaseResult<Boolean> delete(List<Long> ids, boolean isCheck) {
        List<BizFactoryInvoiceOrder> originals = listByIds(ids);
        List<Long> purchaseIds = originals.stream().map(BizFactoryInvoiceOrder::getSourceOrderId).distinct().toList();
        List<BizPurchaseOrderBase> purchases = purchaseQueryService.listByIds(purchaseIds);
        List<Long> roots = purchases.stream().map(purchase -> JHLongUtil.isNotNullOrZero(purchase.getSaleOrderId())
                ? purchase.getSaleOrderId() : purchase.getOrderId()).distinct().toList();
        return BizSourceOrderLockUtil.executeWithSourceLocks(roots, () -> {
            saleQuantityGate.rejectActiveSales(roots, null);
            return deleteUnderSourceLock(ids, isCheck);
        });
    }

    /**
     * 销售变更准备时，只删除本次执行方案中保存的未完成工厂发货单；调用方已核对当前任务并取得关联销售订单的锁。
     *
     * @param ids 当前销售数量变更方案中保存的未完成工厂发货单ID
     * @return 删除结果
     */
    public BaseResult<Boolean> deleteForSaleQuantity(List<Long> ids) {
        return deleteUnderSourceLock(ids, false);
    }

    /**
     * 删除工厂发货单并清理运输方案，已完成的工厂发货单一律禁止删除。
     */
    private BaseResult<Boolean> deleteUnderSourceLock(List<Long> ids, boolean isCheck) {
        if (ids.isEmpty()) {
            return BaseResult.ofSuccess(true);
        }
        log.info("factory invoice delete ids:{}", ids);
        List<BizFactoryInvoiceOrder> noticeOrders = listByIds(ids);
        if (noticeOrders.stream().anyMatch(item -> Objects.equals(item.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_DELETE);
        }
        if (isCheck && CollUtil.isEmpty(noticeOrders)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        List<Long> noticeIds = noticeOrders.stream().map(BizFactoryInvoiceOrder::getNoticeId).toList();
        List<WmsEntryBase> entryBases = wmsEntryBaseService.list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getNoticeId, noticeIds)
                .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue()));
        if (!entryBases.isEmpty()) {
            List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
            List<Long> productIds = wmsEntryProductService.list(new LambdaQueryWrapper<WmsEntryProduct>()
                    .in(WmsEntryProduct::getOrderId, entryIds)).stream().map(WmsEntryProduct::getId).toList();
            if (!productIds.isEmpty()) {
                wmsEntryProductService.update(new LambdaUpdateWrapper<WmsEntryProduct>()
                        .in(WmsEntryProduct::getId, productIds)
                        .set(WmsEntryProduct::getArrivalCount, BigDecimal.ZERO)
                        .set(WmsEntryProduct::getQualifiedNum, BigDecimal.ZERO)
                        .set(WmsEntryProduct::getWarehouseEntryCount, BigDecimal.ZERO));
                entryPositionMapper.delete(new LambdaQueryWrapper<WmsEntryPositionSel>()
                        .in(WmsEntryPositionSel::getOrderRelatedId, productIds));
            }
            // 显式将绑定字段更新为NULL；只传入空值实体时，默认更新规则不会清除noticeId。
            wmsEntryBaseService.update(new LambdaUpdateWrapper<WmsEntryBase>()
                    .in(WmsEntryBase::getEntryId, entryIds)
                    .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(WmsEntryBase::getNoticeId, noticeIds)
                    .set(WmsEntryBase::getIsFactoryDirect, false)
                    .set(WmsEntryBase::getNoticeId, null)
                    .set(WmsEntryBase::getWarehouseId, null)
                    .set(WmsEntryBase::getWarehouseName, null)
                    .set(WmsEntryBase::getLogisticsNum, null)
                    .set(WmsEntryBase::getCarrierName, null));
        }

        LambdaQueryWrapper<BizFactoryInvoiceProduct> pdWrapper = new LambdaQueryWrapper<BizFactoryInvoiceProduct>()
                .in(BizFactoryInvoiceProduct::getNoticeId, ids);
        List<BizFactoryInvoiceProduct> products = factoryInvoiceProductService.list(pdWrapper);
        if (CollUtil.isNotEmpty(products)) {
            List<Long> productIds = products.stream().map(BizFactoryInvoiceProduct::getReceiptProductId).toList();
            factoryInvoiceProductService.removeByIds(productIds);
            LambdaQueryWrapper<BizFactoryInvoiceParcelGroupRelation> parcelRelationWrapper = new LambdaQueryWrapper<BizFactoryInvoiceParcelGroupRelation>()
                    .in(BizFactoryInvoiceParcelGroupRelation::getReceiptProductId, productIds);
            List<BizFactoryInvoiceParcelGroupRelation> parcelRelations = packingParcelGroupRelationService.list(parcelRelationWrapper);
            if (CollUtil.isNotEmpty(parcelRelations)) {
                List<Long> parcelIds = parcelRelations.stream().map(BizFactoryInvoiceParcelGroupRelation::getParcelGroupId).toList();
                packingParcelGroupRelationService.remove(new LambdaQueryWrapper<BizFactoryInvoiceParcelGroupRelation>()
                        .in(BizFactoryInvoiceParcelGroupRelation::getParcelGroupId, parcelIds));
                packingParcelGroupService.removeByIds(parcelIds);
            }
        }
        // 批量归还或删除工厂发货单的运输方案，避免逐单查询和更新。
        List<Long> purchaseIds = noticeOrders.stream().map(BizFactoryInvoiceOrder::getSourceOrderId).distinct().toList();
        List<BizPurchaseOrderBase> purchases = purchaseIds.isEmpty() ? List.of() : purchaseQueryService.listByIds(purchaseIds);
        bizOrderTransPlanService.returnFactoryPlansAfterDelete(noticeOrders, purchases);
        wmsOrderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
        return BaseResult.ofSuccess(removeByIds(ids));
    }

    public List<BizFactoryInvoiceOrderAndProductVo> getAllTenantOrder() {
        return baseMapper.getAllTenantOrder();
    }


    /**
     * 批量修改协作人
     *
     * @param reqVo 修改协作人请求参数
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> updateBatchCoordinator(BizFactoryInvoiceBatchEditReqVo reqVo) {
        if (Objects.isNull(reqVo.getCooperationBy())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.PLEASE_SELECT_COLLABORATOR);
        }
        List<Long> orderIds = reqVo.getOrderIds();
        LambdaUpdateWrapper<BizFactoryInvoiceOrder> wrapper = new LambdaUpdateWrapper<>();
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(orderIds)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            wrapper.in(BizFactoryInvoiceOrder::getNoticeId, orderIds);
        } else {
            BizFactoryInvoiceOrderPageReqVo pageReqVo = reqVo.getReqVo();
            pageReqVo.setPageNum(NumberConstants.ONE);
            pageReqVo.setPageSize(Integer.MAX_VALUE);
            Page<BizFactoryInvoiceOrderPageRespVo> data = findList(pageReqVo).getData();
            List<BizFactoryInvoiceOrderPageRespVo> records = data.getRecords();
            if (CollUtil.isEmpty(records)) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
            }
            wrapper.in(BizFactoryInvoiceOrder::getNoticeId,
                    records.stream().map(BizFactoryInvoiceOrderPageRespVo::getNoticeId).toList());
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        wrapper.set(BizFactoryInvoiceOrder::getCooperationBy, reqVo.getCooperationBy());
        wrapper.set(BizFactoryInvoiceOrder::getUpdateTime, new Date());
        wrapper.eq(BizFactoryInvoiceOrder::getOrgId, user.getOrgId());
        wrapper.set(BizFactoryInvoiceOrder::getUpdateBy, user.getUserId());
        return BaseResult.ofSuccess(update(wrapper));
    }

    public BaseResult<List<SysUser>> prepareds(BizFactoryInvoiceOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.selectPrepareds(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), CommonConstants.SYSTEM_BY)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> coordinators(BizFactoryInvoiceOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> data = baseMapper.selectCoordinators(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        data.forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<Page<SysUser>> follower(BizFactoryInvoiceOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        Page<SysUser> data = baseMapper.follower(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        data.getRecords().forEach(i -> {
            if (ObjectUtil.equals(i.getUserId(), NumberConstants.LONG_ZERO)) {
                i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
            }
        });
        return BaseResult.ofSuccess(data);
    }

    public BaseResult<List<SysUser>> supplierChargeUser(BizFactoryInvoiceOrderPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setData(reqVo, user);
        List<SysUser> supplierChargeUsers = baseMapper.supplierChargeUser(reqVo);
        if (CollUtil.isNotEmpty(supplierChargeUsers)) {
            // 找到realName为空的元素并交换到首位
            for (int i = 0; i < supplierChargeUsers.size(); i++) {
                SysUser sysUser = supplierChargeUsers.get(i);
                if (ObjectUtil.equals(sysUser.getUserId(), NullDefaultConstants.NULL_LONG)) {
                    sysUser.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, UserLocaleContextHolder.getLocale()));
                    Collections.swap(supplierChargeUsers, 0, i);
                    break;
                }
            }
        }
        return BaseResult.ofSuccess(supplierChargeUsers);
    }

    /**
     * 获取提交参数
     *
     * @param instanceId          流程实例id
     * @param noticeId            订单id
     * @param orderCode           订单编号
     * @param factoryInvoiceOrder 订单对象
     * @return pcs提交参数
     */

    private PcsSubmitParam getPcsSubmitParam(Long instanceId, Long noticeId, String orderCode, BizFactoryInvoiceOrder factoryInvoiceOrder) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(instanceId);
        p.setFormId(noticeId);
        p.setFormCode(orderCode);
        p.setPreparedBy(factoryInvoiceOrder.getPreparedBy());
        p.setPreparedName(factoryInvoiceOrder.getPreparedName());
        p.setBillDate(factoryInvoiceOrder.getOrderTime());
        p.setBillType(BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue());
        p.setBizFormData(factoryInvoiceOrder);
        return p;
    }

    /**
     * 先查询采购订单关联的销售订单，再取得该销售订单的锁，重新检查销售变更任务和采购冻结状态。
     * 采购未关联销售订单时，使用采购订单ID加锁，防止同一采购被同时操作。
     */
    private <T> T withPurchaseSource(Long purchaseId, Supplier<T> action) {
        BizPurchaseOrderBase purchase = purchaseQueryService.checkAndGetOrder(purchaseId);
        Long root = JHLongUtil.isNotNullOrZero(purchase.getSaleOrderId()) ? purchase.getSaleOrderId() : purchaseId;
        return BizSourceOrderLockUtil.executeWithSourceLocks(List.of(root), () -> {
            saleQuantityGate.rejectActiveSales(List.of(root), null);
            saleQuantityGate.holdPurchases(List.of(purchaseId));
            BizPurchaseOrderBase current = purchaseQueryService.getOne(new LambdaQueryWrapper<BizPurchaseOrderBase>()
                    .eq(BizPurchaseOrderBase::getOrderId, purchaseId).last("FOR UPDATE"));
            if (current == null || !Objects.equals(purchase.getSaleOrderId(), current.getSaleOrderId())
                    || !Objects.equals(purchase.getSaleOrderType(), current.getSaleOrderType())) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, purchaseId, "采购销售来源已变化");
            }
            if (Boolean.TRUE.equals(current.getOrderFreezeStatus())) {
                throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
            }
            return action.get();
        });
    }

    /**
     * 优先使用当前工厂发货单已绑定的入库草稿；未绑定时按创建时间选择，不能占用其他工厂发货单已绑定的草稿。
     */
    private WmsEntryBase selectFactoryEntry(List<WmsEntryBase> entries, Long noticeId) {
        List<WmsEntryBase> bound = entries.stream().filter(entry -> Objects.equals(entry.getNoticeId(), noticeId)).toList();
        if (bound.size() == 1) {
            return bound.get(0);
        }
        if (!bound.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, noticeId, "工厂活动入库绑定不唯一");
        }
        return findUnboundFactoryEntry(entries)
                .orElseThrow(() -> new ServiceException(BusinessCenterErrorCode.E39419));
    }

    private Optional<WmsEntryBase> findUnboundFactoryEntry(List<WmsEntryBase> entries) {
        return entries.stream().filter(entry -> !JHLongUtil.isNotNullOrZero(entry.getNoticeId()))
                .min(Comparator.comparing(WmsEntryBase::getCreateTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(WmsEntryBase::getEntryId));
    }

    /**
     * 按新建工厂单的绑定规则，只读计算选中入库草稿上可用于直发的采购明细。
     *
     * @param entryDrafts 本采购单的未完成标准入库草稿
     * @param purchaseProducts 本采购单全部产品明细
     * @return 采购产品行 ID 到正数可直发余量的映射
     */
    public Map<Long, BigDecimal> getNewFactoryDirectQuantities(List<WmsEntryBase> entryDrafts,
                                                               List<BizPurchaseOrderProduct> purchaseProducts) {
        Optional<WmsEntryBase> selectedEntry = findUnboundFactoryEntry(entryDrafts);
        if (selectedEntry.isEmpty()) {
            return Map.of();
        }

        Map<Long, List<WmsEntryProduct>> rowsBySnapshot = wmsEntryProductService
                .getProductListByEntryIds(List.of(selectedEntry.get().getEntryId())).stream()
                .filter(row -> row.getSkuSnapshotId() != null)
                .collect(Collectors.groupingBy(WmsEntryProduct::getSkuSnapshotId));
        Map<Long, Long> purchaseRowsBySku = purchaseProducts.stream()
                .filter(product -> product.getSkuPdId() != null)
                .collect(Collectors.groupingBy(BizPurchaseOrderProduct::getSkuPdId, Collectors.counting()));

        Map<Long, BigDecimal> quantities = new HashMap<>();
        for (BizPurchaseOrderProduct product : purchaseProducts) {
            // 保存时要求采购 SKU 来源唯一，预填只返回能匹配到入库草稿的明细。
            if (product.getSaleNum() == null || product.getSaleNum().signum() <= 0
                    || purchaseRowsBySku.getOrDefault(product.getSkuPdId(), 0L) != 1L) {
                continue;
            }
            List<WmsEntryProduct> matches = rowsBySnapshot.getOrDefault(product.getSkuSnapshotId(), List.of());
            if (matches.size() != 1) {
                continue;
            }
            WmsEntryProduct row = matches.get(0);
            BigDecimal capacity = getFactoryDirectCapacity(row);
            if (Objects.equals(row.getSpuSnapshotId(), product.getSpuSnapshotId())
                    && Objects.equals(row.getSkuPdId(), product.getSkuPdId()) && capacity.signum() > 0) {
                quantities.put(product.getId(), capacity);
            }
        }
        return quantities;
    }

    private BigDecimal getFactoryDirectCapacity(WmsEntryProduct product) {
        return Objects.requireNonNullElse(product.getNeedFreezeNum(), BigDecimal.ZERO)
                .min(Objects.requireNonNullElse(product.getUnEntryCount(), BigDecimal.ZERO));
    }

    /**
     * 本次直发数量不能超过所绑定入库草稿的可直发数量；其他入库草稿有剩余数量也不能借用。
     */
    private void checkSelectedEntryBudget(Long entryId, List<BizFactoryInvoiceProduct> products) {
        Map<Long, List<WmsEntryProduct>> rows = wmsEntryProductService.getProductByOrderId(entryId, true).stream()
                .collect(Collectors.groupingBy(WmsEntryProduct::getSkuSnapshotId));
        for (BizFactoryInvoiceProduct product : products) {
            List<WmsEntryProduct> matches = rows.getOrDefault(product.getSkuSnapshotId(), List.of());
            BigDecimal capacity = matches.size() == 1 ? getFactoryDirectCapacity(matches.get(0)) : BigDecimal.ZERO;
            if (matches.size() != 1 || !Objects.equals(matches.get(0).getSpuSnapshotId(), product.getSpuSnapshotId())
                    || product.getExpectNum() == null || product.getExpectNum().signum() < 0
                    || product.getExpectNum().compareTo(capacity) > 0) {
                throw new ServiceException(capacity.signum() <= 0
                        ? BusinessCenterErrorCode.SALE_CHANGE_FACTORY_NO_REMAINING_QUANTITY
                        : BusinessCenterErrorCode.SALE_CHANGE_FACTORY_QUANTITY_EXCEEDS_BUDGET,
                        product.getSkuPdCode(), capacity, product.getExpectNum());
            }
        }
    }

}
