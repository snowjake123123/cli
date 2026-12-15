package com.huake.erp.business.service.supply;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.pv.util.SupplyVersionUtil;
import com.huake.erp.business.service.wms.SupplyPlanReservationRemoteService;
import com.huake.erp.business.service.wms.SupplyPlanReservationSagaService;
import com.huake.erp.business.service.wms.model.SupplyPlanSubmitContext;
import com.huake.erp.business.util.BizSourceOrderLockUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.supply.BizSupplyCoordinatorReqVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanEditVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanReqVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPdList;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanPageVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductHistoryVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductSkuHistoryVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.FuzzyMatcherUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.follower.service.FollowerAllocationService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NullDefaultConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysRoleMenuService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 供货计划单服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Service
@Slf4j
public class BizSupplyPlanService extends ServiceImpl<BizSupplyPlanMapper, BizSupplyPlanBase> {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;

    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private BizSupplyPlanService selfService;
    @Resource
    private BizSupplyPlanProductSkuService supplyPlanProductSkuService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;
    @Resource
    private WmsInvoiceQueryService invoiceService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private SysRoleMenuService sysRoleMenuService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FollowerAllocationService followerAllocationService;
    @Resource
    private com.huake.erp.business.service.BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private com.huake.erp.file.service.SysFileService sysFileService;
    @Resource
    private BizSupplyPlanAggregateQueryService supplyPlanAggregateQueryService;
    @Resource
    private SupplyPlanReservationRemoteService supplyPlanReservationRemoteService;
    @Resource
    private SupplyPlanReservationSagaService supplyPlanReservationSagaService;
    @Resource
    private SagaCoordinatorService sagaCoordinatorService;

    /**
     * 分页查询
     *
     * @param reqVo 查询参数实体类
     * @return 分页列表数据
     */
    public BaseResult<Page<BizSupplyPlanPageVo>> findList(BizSupplyPlanReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<BizSupplyPlanPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (CharSequenceUtil.isNotBlank(reqVo.getKeyword())) {
            reqVo.setFuzzyQuerySystemCreate(FuzzyMatcherUtil.isMatchIgnoreSpaces(reqVo.getKeyword(), CommonConstants.SYSTEM_CREATOR));
        }
        Page<BizSupplyPlanPageVo> iPage = baseMapper.findList(page, reqVo);
        List<BizSupplyPlanPageVo> records = iPage.getRecords();
        List<Long> creatorIds = records.stream().map(BizSupplyPlanPageVo::getCreateBy).toList();
        Map<Long, String> userMap = sysUserQueryService.getUserIdNameMapByUserIds(creatorIds);
        Locale locale = UserLocaleContextHolder.getLocale();
        records.forEach(i -> {
            if (Objects.nonNull(i.getCreateBy())) {
                if (CommonConstants.SYSTEM_BY.equals(i.getCreateBy())) {
                    i.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                } else {
                    if (userMap.containsKey(i.getCreateBy())) {
                        i.setCreateName(userMap.get(i.getCreateBy()));
                    }
                }
            }
        });
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 生成供货计划，并按真实销售订单追溯同组织询价关联。
     *
     * @param supplyPlanVo 供货计划及产品信息
     * @return 是否生成成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean generate(BizSupplyPlanVo supplyPlanVo) {
        saleQuantityGate.holdFulfillment(Collections.singletonList(supplyPlanVo.getSupplyPlanBase().getSourceOrderId()));

        log.info("----> [生成供货计划单] - 入参: {}", supplyPlanVo.toString());
        if (generateCheckValidity(supplyPlanVo)) {
            return false;
        }
        List<BizSupplyPlanProduct> supplyPlanProducts = supplyPlanVo.getSupplyPlanProducts();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 构建基本信息
        BizSupplyPlanBase supplyPlanBase = supplyPlanVo.getSupplyPlanBase();
        supplyPlanBase.setId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.SUPPLY_PLAN,
                BizSourceBillTypeEnum.SUPPLY_PLAN, supplyPlanBase.getId(), "", user.getOrgId(), user.getTenantId());
        supplyPlanBase.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        supplyPlanBase.setBillDate(new Date());
        supplyPlanBase.setStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        supplyPlanBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        Long maker = followerAllocationService.allocateSupplyOrderMaker(supplyPlanBase.getSaleOrderId(),
                supplyPlanBase.getSaleOrderType(),
                supplyPlanProducts.stream().map(BizSupplyPlanProduct::getPdId).collect(Collectors.toList()),
                user.getOrgId(), user.getTenantId());
        if (Objects.nonNull(maker)) {
            supplyPlanBase.setPreparedBy(maker);
            supplyPlanBase.setPreparedName(sysUserQueryService.getUserName(maker));
        } else {
            supplyPlanBase.setPreparedBy(CommonConstants.SYSTEM_BY);
            supplyPlanBase.setPreparedName(null);
        }
        // 售后供货计划的直接源单为售后单，询价须沿实际销售订单追溯；未匹配时清空旧关联。
        InqSaleInquiry inqSaleInquiry = baseMapper.querySaleInquiryIdBySaleId(supplyPlanBase.getSaleOrderId(),
                supplyPlanBase.getSaleOrderType(), supplyPlanBase.getOrgId());
        supplyPlanBase.setSaleInquiryId(inqSaleInquiry == null ? null : inqSaleInquiry.getInquiryId());
        supplyPlanBase.setSaleSheetCode(inqSaleInquiry == null ? null : inqSaleInquiry.getSheetCode());
        supplyPlanBase.setPurInquiryId(inqSaleInquiry == null ? null : inqSaleInquiry.getPurInquiryId());
        supplyPlanBase.setPurSheetCode(inqSaleInquiry == null ? null : inqSaleInquiry.getPurInquiryCode());
        // 保存基本信息
        save(supplyPlanBase);

        // 发送待供货订单消息给分配到的制单人
        if (Objects.nonNull(maker)) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(Collections.singleton(maker));
            messagePushParam.setOrgId(supplyPlanBase.getOrgId());
            messagePushParam.setTenantId(user.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{supplyPlanBase.getCode()});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(supplyPlanBase.getId(), BizSourceBillTypeEnum.SUPPLY_PLAN, supplyPlanBase.getCode(), maker));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PENDING_SUPPLY_PLAN_MSG, messagePushParam);
        }
        // 构建产品信息 因为会有复购单所以需要保存sku快照
        List<BizSupplyPlanProductSku> supplyPlanProductSkus = new ArrayList<>();
        List<BizProductSkuSnapshot> skuSnapshotList = new ArrayList<>();
        supplyPlanProducts.forEach(i -> {
            i.setSupplyPlanId(supplyPlanBase.getId());
            i.setProductId(IdWorker.getId());
            i.setOrgId(user.getOrgId());
            i.setTenantId(user.getTenantId());
            Map<Long, Long> skuSnapshotIdMap = new HashMap<>();
            for (BizSupplyPlanProductSku bizSupplyPlanProductSku : i.getSkuList()) {
                bizSupplyPlanProductSku.setProductSkuId(IdWorker.getId());
                bizSupplyPlanProductSku.setProductId(i.getProductId());
                bizSupplyPlanProductSku.setOrgId(user.getOrgId());
                bizSupplyPlanProductSku.setTenantId(user.getTenantId());
                // 同样的skuPdId使用同一个快照
                if (skuSnapshotIdMap.containsKey(bizSupplyPlanProductSku.getSkuPdId())) {
                    bizSupplyPlanProductSku.setSkuSnapshotId(skuSnapshotIdMap.get(bizSupplyPlanProductSku.getSkuPdId()));
                }
                if (Objects.nonNull(bizSupplyPlanProductSku.getSkuSnapshotId()) && !skuSnapshotIdMap.containsKey(bizSupplyPlanProductSku.getSkuPdId())) {
                    BizProductSkuSnapshot skuSnapshot = new BizProductSkuSnapshot();
                    BeanUtils.copyProperties(bizSupplyPlanProductSku, skuSnapshot);
                    long skuSnapshotId = IdWorker.getId();
                    skuSnapshot.setSkuSnapshotId(skuSnapshotId);
                    bizSupplyPlanProductSku.setSkuSnapshotId(skuSnapshotId);
                    skuSnapshotList.add(skuSnapshot);
                    skuSnapshotIdMap.put(bizSupplyPlanProductSku.getSkuPdId(), skuSnapshotId);
                }
                supplyPlanProductSkus.add(bizSupplyPlanProductSku);
            }
        });
        // 保存产品信息
        supplyPlanProductService.saveBatch(supplyPlanProducts);
        // 保存产品sku信息
        supplyPlanProductSkuService.saveBatch(supplyPlanProductSkus);
        // 保存sku快照
        productSpuSnapshotService.generateSnapshotWithSku(skuSnapshotList);
        orderTraceService.insert(BizSourceBillTypeEnum.SUPPLY_PLAN, supplyPlanBase.getId(),
                supplyPlanBase.getCode(), supplyPlanBase.getSourceOrderId());
        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(supplyPlanBase.getId(), supplyPlanBase.getCode(), remarks);
        return true;
    }

    private static boolean generateCheckValidity(BizSupplyPlanVo supplyPlanVo) {
        if (Objects.isNull(supplyPlanVo)) {
            return true;
        }
        if (Objects.isNull(supplyPlanVo.getSupplyPlanBase())) {
            return true;
        }
        return CollUtil.isEmpty(supplyPlanVo.getSupplyPlanProducts());
    }

    /**
     * 修改
     *
     * @param editVo 供货计划单信息
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSupplyPlanBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizSupplyPlanBase.class, ids = "#id", statusColumn = "status")
    public BaseResult<Object> edit(Long id, BizSupplyPlanEditVo editVo) {
        saleQuantityGate.holdPlans(Collections.singletonList(id));

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        normalizeEditVoSkuList(editVo);
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        // 合法性校验
        updateCheckValidity(editVo, supplyPlanBase);

        BeanUtils.copyProperties(editVo, supplyPlanBase);
        if (PcsFlowStateEnum.REJECTED.getCode().equals(supplyPlanBase.getFlowStatus())) {
            processOperation.disable(id);
        }
        if (Objects.isNull(editVo.getCooperationBy())) {
            supplyPlanBase.setCooperationBy(CommonConstants.ZERO_LONG);
        }
        supplyPlanBase.setUpdateBy(user.getUserId());
        supplyPlanBase.setUpdateTime(new Date());
        boolean update = updateById(supplyPlanBase);
        if (update) {
            // 更新产品信息
            List<BizSupplyPlanProduct> supplyPlanProducts = editVo.getSupplyPlanProducts();
            // 更新sku信息
            updateSkuSnapshotInfo(id, supplyPlanProducts, user);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 更新sku信息
     *
     * @param id                 供货计划单id
     * @param supplyPlanProducts 供货计划单产品信息
     * @param user               当前用户信息
     */
    private void updateSkuSnapshotInfo(Long id, List<BizSupplyPlanProduct> supplyPlanProducts, SecurityUserInfo user) {
        updateSkuSnapshotInfo(id, supplyPlanProducts, user, true);
    }

    private void updateSkuSnapshotInfo(Long id, List<BizSupplyPlanProduct> supplyPlanProducts,
                                       SecurityUserInfo user, boolean inventoryConfirmed) {
        // 拆单后同一源单可能存在多张供货计划单，拆出的新单sku行会沿用原单的快照id（共享快照）。
        // 收集同源其他计划单已使用的sku快照：本单命中相同sku时直接复用原快照、不再新建，且删除时保护，
        // 避免删除共享快照破坏其他（已完成的）计划单。
        Map<Long, Long> siblingSnapshotMap = getSiblingSkuSnapshotMap(id);
        Set<Long> protectSnapshotIds = new HashSet<>(siblingSnapshotMap.values());
        // 删除原产品sku信息（仅删除未被其他计划单复用的快照）
        supplyPlanProductSkuService.deleteBySupplyPlanId(id, protectSnapshotIds);
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        List<BizProductSkuSnapshot> skuSnapshotList = new ArrayList<>();
        supplyPlanProducts.forEach(v -> {
            v.getSkuList().forEach(i -> {
                i.setProductId(v.getProductId());
                i.setSpuSnapshotId(v.getSpuSnapshotId());
                i.setOrgId(user.getOrgId());
                i.setTenantId(user.getTenantId());
                if (Objects.equals(i.getStockUp(), BizPdStockUpEnum.REPERTORY.getStockUp())) {
                    i.setReceiptQuantity(inventoryConfirmed
                            ? AmountUtil.add(i.getSkuNormalQuantity(), i.getSkuGiveawayQuantity()) : BigDecimal.ZERO);
                }
            });
            BigDecimal receiptQuantity = v.getSkuList().stream().map(BizSupplyPlanProductSku::getReceiptQuantity).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            v.setReceiptQuantity(receiptQuantity);
        });

        List<Long> skuPdIds = Lists.newArrayList();
        for (BizSupplyPlanProduct supplyPlanProduct : supplyPlanProducts) {
            List<BizSupplyPlanProductSku> skuList = supplyPlanProduct.getSkuList();
            List<Long> skuPdIdList = skuList.stream().map(BizSupplyPlanProductSku::getSkuPdId).filter(Objects::nonNull).toList();
            if (CollUtil.isNotEmpty(skuPdIdList)) {
                skuPdIds.addAll(skuPdIdList);
            }

        }
        List<BizSupplyPlanProductSku> planProductSkuList = supplyPlanProducts.stream().flatMap(i -> i.getSkuList().stream()).toList();
        Map<Long, PdInfoSku> pdInfoSkuMap = new HashMap<>();
        if (CollUtil.isNotEmpty(skuPdIds)) {
            List<PdInfoSku> pdInfoSkus = pdInfoSkuService.listByIds(skuPdIds);
            pdInfoSkuMap = pdInfoSkus.stream().collect(Collectors.toMap(PdInfoSku::getSkuPdId, Function.identity()));
        }

        Map<Long, Long> skuSnapshopIdMap = new HashMap<>();
        Map<Long, PdInfoSku> finalPdInfoSkuMap = pdInfoSkuMap;
        planProductSkuList.forEach(i -> {
            if (Objects.isNull(i.getSkuPdId())) {
                return;
            }
            // 同源其他计划单已有该sku快照 -> 复用原来的快照信息，不删除也不新建
            Long reuseSnapshotId = siblingSnapshotMap.get(i.getSkuPdId());
            if (Objects.nonNull(reuseSnapshotId)) {
                i.setSkuSnapshotId(reuseSnapshotId);
                skuSnapshopIdMap.put(i.getSkuPdId(), reuseSnapshotId);
                return;
            }
            if (skuSnapshopIdMap.containsKey(i.getSkuPdId())) {
                i.setSkuSnapshotId(skuSnapshopIdMap.get(i.getSkuPdId()));
                return;
            }
            BizProductSkuSnapshot skuSnapshot = new BizProductSkuSnapshot();
            BeanUtils.copyProperties(i, skuSnapshot);
            long skuSnapshotId = IdWorker.getId();
            skuSnapshot.setSkuSnapshotId(skuSnapshotId);
            skuSnapshot.setOrgId(orgId);
            skuSnapshot.setTenantId(tenantId);
            i.setSkuSnapshotId(skuSnapshotId);
            if (finalPdInfoSkuMap.containsKey(i.getSkuPdId())) {
                PdInfoSku pdInfoSku = finalPdInfoSkuMap.get(i.getSkuPdId());
                skuSnapshot.setManufacturerNo(pdInfoSku.getManufacturerNo());
                skuSnapshot.setProductionCycle(pdInfoSku.getProductionCycle());
                skuSnapshot.setSkuPdRemark(pdInfoSku.getRemarks());
            }
            skuSnapshopIdMap.put(i.getSkuPdId(), skuSnapshotId);
            skuSnapshotList.add(skuSnapshot);
        });
        productSpuSnapshotService.generateSnapshotWithSku(skuSnapshotList);
        // 保存产品sku信息
        supplyPlanProductSkuService.saveBatch(planProductSkuList);

        // 库存备货行的入库数量随sku行一起落库：spu行receipt此前仅内存赋值，
        // 导致 sumReceiptByPdId（读spu行）漏算备货量、销售订单行入库回写少算
        List<BizSupplyPlanProduct> receiptUpdates = supplyPlanProducts.stream().map(v -> {
            BizSupplyPlanProduct update = new BizSupplyPlanProduct();
            update.setProductId(v.getProductId());
            update.setReceiptQuantity(v.getReceiptQuantity());
            return update;
        }).toList();
        supplyPlanProductService.updateBatchById(receiptUpdates);
    }

    /**
     * 收集"同源单其他计划单"已使用的sku快照：skuPdId -> skuSnapshotId
     * 用于拆单场景复用快照、并保护共享快照不被删除
     *
     * @param currentPlanId 当前计划单id
     * @return skuPdId -> 已存在的sku快照id
     */
    private Map<Long, Long> getSiblingSkuSnapshotMap(Long currentPlanId) {
        Map<Long, Long> map = new HashMap<>();
        BizSupplyPlanBase current = getById(currentPlanId);
        if (Objects.isNull(current) || Objects.isNull(current.getSourceOrderId())) {
            return map;
        }
        List<BizSupplyPlanBase> siblings = list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getSourceOrderId, current.getSourceOrderId())
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(BizSupplyPlanBase::getId, currentPlanId));
        if (CollUtil.isEmpty(siblings)) {
            return map;
        }
        List<Long> siblingIds = siblings.stream().map(BizSupplyPlanBase::getId).toList();
        for (BizSupplyPlanProduct product : supplyPlanProductService.listBySupplyPlanIdList(siblingIds)) {
            for (BizSupplyPlanProductSku sku : CollUtil.emptyIfNull(product.getSkuList())) {
                if (Objects.nonNull(sku.getSkuPdId()) && Objects.nonNull(sku.getSkuSnapshotId())) {
                    map.putIfAbsent(sku.getSkuPdId(), sku.getSkuSnapshotId());
                }
            }
        }
        return map;
    }

    private void updateCheckValidity(BizSupplyPlanEditVo editVo, BizSupplyPlanBase supplyPlanBase) {
        if (Objects.isNull(supplyPlanBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        if (Objects.isNull(editVo)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_PARAM_EXCEPTION);
        }
        if (Objects.nonNull(editVo.getFollowerId())) {
            SysUser user = sysUserQueryService.getById(editVo.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(supplyPlanBase.getStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.E39468);
        }
        if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(supplyPlanBase.getFlowStatus())
                && !PcsFlowStateEnum.REJECTED.getCode().equals(supplyPlanBase.getFlowStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.E39469);
        }
    }

    public BizSupplyPlanBase checkAndGetById(Long supplyPlanId) {
        BizSupplyPlanBase supplyPlanBase = getById(supplyPlanId);
        if (Objects.isNull(supplyPlanBase)) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }
        return supplyPlanBase;
    }

    /**
     * 查询详情
     *
     * @param id 供货计划单id
     * @return 供货计划单信息
     */
    public BaseResult<BizSupplyPlanVo> findById(Long id) {
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (!Objects.equals(supplyPlanBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }
        if (Objects.nonNull(supplyPlanBase.getFollowerId())) {
            supplyPlanBase.setFollowerName(sysUserQueryService.getUserName(supplyPlanBase.getFollowerId()));
        }
        if (Objects.nonNull(supplyPlanBase.getCooperationBy()) && !CommonConstants.ZERO_LONG.equals(supplyPlanBase.getCooperationBy())) {
            SysUser cooperation = sysUserQueryService.getUserById(supplyPlanBase.getCooperationBy());
            supplyPlanBase.setCooperationName(cooperation.getRealName());
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CommonConstants.SYSTEM_BY.equals(supplyPlanBase.getCreateBy())) {
            supplyPlanBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        } else {
            SysUser user = sysUserQueryService.getUserById(supplyPlanBase.getCreateBy());
            if (Objects.isNull(user)) {
                supplyPlanBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
            } else {
                supplyPlanBase.setCreateName(user.getRealName());
            }
        }
        BizSupplyPlanVo supplyPlanVo = new BizSupplyPlanVo();
        supplyPlanVo.setSupplyPlanBase(supplyPlanBase);
        return BaseResult.ofSuccess(supplyPlanVo);
    }

    /**
     * 查看页面发起审核
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> viewApprove(Long id, Long instanceId) {
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        List<BizSupplyPlanProduct> supplyPlanProducts = supplyPlanProductService.getProductBySupplyPlanId(supplyPlanBase.getId());
        BizSupplyPlanEditVo editVo = BeanUtil.copyProperties(supplyPlanBase, BizSupplyPlanEditVo.class);
        editVo.setSupplyPlanProducts(supplyPlanProducts);
        editVo.setInstanceId(instanceId);
        setPrepare(editVo);
        return selfService.approve(id, editVo);
    }


    /**
     * 审核
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSupplyPlanBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizSupplyPlanBase.class, ids = "#id", statusColumn = "status")
    public BaseResult<Object> approve(Long id, BizSupplyPlanEditVo editVo) {
        saleQuantityGate.holdPlans(Collections.singletonList(id));

        SecurityUserInfo user = SecurityUtil.getUser();
        normalizeEditVoSkuList(editVo);
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        // 基础版组织无 WMS 库存与占用承诺，可占量预检整体跳过，备货方式为库存时不做库存拦截
        if (!SupplyVersionUtil.isSaasBaseVersion(user)) {
            List<Long> skuPdIdList = supplyPlanReservationRemoteService.insufficientReservableSkuIds(
                    supplyPlanBase, editVo.getSupplyPlanProducts());
            if (CollUtil.isNotEmpty(skuPdIdList)) {
                return BaseResult.ofSuccessWithErrorCodeI18nKey(BusinessCenterErrorCode.E39489, skuPdIdList);
            }
        }
        // 合法性校验
        approveCheckValidity(editVo, supplyPlanBase);
        // 判断产品sku是否被禁用
        checkProductSkuIsEnable(editVo);
        // 校验数量是否合法
        checkProductQuantity(editVo.getSupplyPlanProducts());
        // 处理数据
        dataProcessing(id, editVo, user);
        // 发起审核
        processOperation.createProcess(getPcsSubmitParam(editVo.getInstanceId(), id, supplyPlanBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvalPass)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::approvalReject)
                .setStateColumn(BizSupplyPlanBase::getFlowStatus)
                .start();
        return BaseResult.ofSuccess();
    }

    private void approveCheckValidity(BizSupplyPlanEditVo editVo, BizSupplyPlanBase supplyPlanBase) {
        if (Objects.isNull(supplyPlanBase)) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(supplyPlanBase.getStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.E39472);
        }
        if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(supplyPlanBase.getFlowStatus())
                && !PcsFlowStateEnum.REJECTED.getCode().equals(supplyPlanBase.getFlowStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.E39473);
        }
        if (Objects.isNull(editVo)) {
            throw new ServiceException(BusinessCenterErrorCode.E39474);
        }
        if (Objects.nonNull(editVo.getFollowerId())) {
            SysUser user = sysUserQueryService.getById(editVo.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        if (!BizCommonCheckUtils.isEnableApproval(editVo.getInstanceId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39475);
        }
    }

    private void dataProcessing(Long id, BizSupplyPlanEditVo editVo, SecurityUserInfo user) {
        LambdaUpdateWrapper<BizSupplyPlanBase> wrapper = new LambdaUpdateWrapper<>();
        if (CharSequenceUtil.isNotBlank(editVo.getRemark())) {
            wrapper.set(BizSupplyPlanBase::getRemark, editVo.getRemark());
        }

        wrapper.set(BizSupplyPlanBase::getInstanceId, editVo.getInstanceId())
                .set(BizSupplyPlanBase::getCooperationBy, editVo.getCooperationBy())
                .set(BizSupplyPlanBase::getFollowerId, editVo.getFollowerId())
                .set(BizSupplyPlanBase::getPreparedBy, editVo.getPreparedBy())
                .set(BizSupplyPlanBase::getPreparedName, editVo.getPreparedName())
                .set(BizSupplyPlanBase::getUpdateBy, user.getUserId())
                .set(BizSupplyPlanBase::getUpdateTime, new Date())
                .eq(BizSupplyPlanBase::getId, id);
        update(wrapper);
        // 获取最新可用库存信息
        List<BizSupplyPlanProduct> supplyPlanProducts = editVo.getSupplyPlanProducts();
        setSupplyPlanPdInv(supplyPlanProducts);
        updateSkuSnapshotInfo(id, supplyPlanProducts, user);
        List<BizSupplyPlanProductSku> planProductSkuList = editVo.getSupplyPlanProducts().stream().flatMap(i -> i.getSkuList().stream()).toList();
        supplyPlanProductSkuService.updateBatchById(planProductSkuList);
    }

    private void setSupplyPlanPdInv(List<BizSupplyPlanProduct> supplyPlanProducts) {
        List<BizSupplyPlanProductSku> planProductSkuList = supplyPlanProducts.stream().flatMap(product -> product.getSkuList().stream()).toList();
        List<Long> skuPdIds = supplyPlanProducts.stream().flatMap(product -> product.getSkuList().stream()).toList().stream()
                .filter(sku -> sku.totalPlannedQuantity().signum() > 0)
                .map(BizSupplyPlanProductSku::getSkuPdId).filter(Objects::nonNull).toList();
        // 设置可用库存
        if (CollUtil.isNotEmpty(skuPdIds)) {
            Map<Long, BigDecimal> pdInvMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(skuPdIds);
            planProductSkuList.forEach(i -> i.setAvailableStock(pdInvMap.getOrDefault(i.getSkuPdId(), BigDecimal.ZERO)));
        }
    }

    public PcsBizEventResult approvalReject(Long formId) {
        // 更改审批状态
        update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getUpdateTime, new Date())
                .set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .eq(BizSupplyPlanBase::getId, formId));
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult approvalPass(Long formId) {
        // 更改审批状态
        update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getUpdateTime, new Date())
                .set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .eq(BizSupplyPlanBase::getId, formId));
        return PcsBizEventResult.success();
    }

    private void submitCheckValidity(BizSupplyPlanEditVo editVo, BizSupplyPlanBase supplyPlanBase) {
        if (Objects.isNull(supplyPlanBase)) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }
        if (Objects.isNull(editVo)) {
            throw new ServiceException(BusinessCenterErrorCode.E39474);
        }
        if (Objects.nonNull(editVo.getFollowerId())) {
            SysUser user = sysUserQueryService.getById(editVo.getFollowerId());
            if (Objects.isNull(user) || Objects.equals(user.getUserStatus(), EnableDisableEnum.DISABLE.getValue())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_FOLLOWER_NOT_EXIST_OR_DISABLE);
            }
        }
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(supplyPlanBase.getStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.E39476);
        }
        if (BizCommonCheckUtils.isEnableApproval(editVo.getInstanceId())) {
            // 开启审批
            if (!PcsFlowStateEnum.AGREED.getCode().equals(supplyPlanBase.getFlowStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.E39477);
            }
        } else {
            if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(supplyPlanBase.getFlowStatus())
                    && !PcsFlowStateEnum.AGREED.getCode().equals(supplyPlanBase.getFlowStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.E39478);
            }
        }
        // SPU及SKU数量校验（拆单模型：允许部分发货，发货数量为0的sku行视为未选择、整体忽略）
        normalizeEditVoSkuList(editVo);
        if (CollUtil.isEmpty(editVo.getSupplyPlanProducts())) {
            throw new ServiceException(BusinessCenterErrorCode.E39482);
        }
        // 本次提交发货总量必须大于0
        List<BizSupplyPlanProductSku> submitSkuList = editVo.getSupplyPlanProducts().stream()
                .flatMap(i -> i.getSkuList().stream())
                .filter(sku -> AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity()).compareTo(BigDecimal.ZERO) > 0)
                .toList();
        if (CollUtil.isEmpty(submitSkuList)) {
            // 提示语带出本次提交涉及的SKU编码，便于直接定位是哪几个SKU未填数量
            List<Long> submitSkuPdIdList = editVo.getSupplyPlanProducts().stream()
                    .flatMap(i -> i.getSkuList().stream())
                    .map(BizSupplyPlanProductSku::getSkuPdId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            String submitSkuCodes = CollUtil.isEmpty(submitSkuPdIdList) ? "-"
                    : pdInfoSkuService.listByIds(submitSkuPdIdList).stream()
                            .map(PdInfoSku::getSkuPdCode)
                            .filter(CharSequenceUtil::isNotBlank)
                            .distinct()
                            .collect(Collectors.joining(", "));
            throw new ServiceException(BusinessCenterErrorCode.E39595, submitSkuCodes);
        }
        // 校验租户功能是否开启
        List<Integer> stockUpList = submitSkuList.stream().map(BizSupplyPlanProductSku::getStockUp).filter(Objects::nonNull).toList();
        validSubmit(stockUpList);
        // 数据库产品信息（应发口径 = 订单量 - 已发量）；
        // 必须用全字段查询：listBySupplyPlanId 的SQL不返回 sent_normal_quantity/sent_giveaway_quantity，
        // 取到null会被AmountUtil当0处理，导致应发被算成订单总量而超发
        List<BizSupplyPlanProduct> dbProducts = supplyPlanProductService.list(new LambdaQueryWrapper<BizSupplyPlanProduct>()
                .eq(BizSupplyPlanProduct::getSupplyPlanId, supplyPlanBase.getId()));
        Map<Long, BizSupplyPlanProduct> dbProductByProductId = dbProducts.stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getProductId, Function.identity(), (v1, v2) -> v1));
        for (BizSupplyPlanProduct supplyPlanProduct : editVo.getSupplyPlanProducts()) {
            List<BizSupplyPlanProductSku> skuList = supplyPlanProduct.getSkuList();
            List<BizSupplyPlanProductSku> filledSkuList = skuList.stream()
                    .filter(sku -> AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity()).compareTo(BigDecimal.ZERO) > 0)
                    .toList();
            if (CollUtil.isEmpty(filledSkuList)) {
                continue;
            }
            // 供货方式判重（仅校验已填数量的行）
            long stockUpCount = filledSkuList.stream().map(BizSupplyPlanProductSku::getSkuStockUp).distinct().count();
            if (CollUtil.size(filledSkuList) != stockUpCount) {
                throw new ServiceException(BusinessCenterErrorCode.E39491, supplyPlanProduct.getPdCode());
            }
            for (BizSupplyPlanProductSku planProductSku : filledSkuList) {
                if (Objects.isNull(planProductSku.getSkuPdId()) || Objects.isNull(planProductSku.getStockUp())) {
                    throw new ServiceException(BusinessCenterErrorCode.E39483);
                }
            }
            // 本次发货数量不得大于应发数量（拆单：不再要求等于订单量）
            BizSupplyPlanProduct dbProduct = Objects.nonNull(supplyPlanProduct.getProductId())
                    ? dbProductByProductId.get(supplyPlanProduct.getProductId()) : null;
            if (Objects.isNull(dbProduct)) {
                // 普通表查询的 pdId 恒为 null（快照父类 @TableField(exist=false)），兜底匹配改用真实列 spuSnapshotId
                dbProduct = dbProducts.stream().filter(p -> Objects.nonNull(p.getSpuSnapshotId())
                        && Objects.equals(p.getSpuSnapshotId(), supplyPlanProduct.getSpuSnapshotId()))
                        .findFirst().orElse(null);
            }
            if (Objects.isNull(dbProduct)) {
                throw new ServiceException(BusinessCenterErrorCode.E39471);
            }
            BigDecimal batchNormal = filledSkuList.stream().map(BizSupplyPlanProductSku::getSkuNormalQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal batchGiveaway = filledSkuList.stream().map(BizSupplyPlanProductSku::getSkuGiveawayQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal remainNormal = AmountUtil.subtractSevenPlaces(dbProduct.getNormalQuantity(), dbProduct.getSentNormalQuantity());
            if (batchNormal.compareTo(remainNormal) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39592, resolveDbProductPdCode(dbProduct));
            }
            BigDecimal remainGiveaway = AmountUtil.subtractSevenPlaces(dbProduct.getGiveawayQuantity(), dbProduct.getSentGiveawayQuantity());
            if (batchGiveaway.compareTo(remainGiveaway) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39592, resolveDbProductPdCode(dbProduct));
            }
        }
    }

    /**
     * 错误提示取产品编码：dbProducts 走普通表查询，pdCode 在快照父类上是 @TableField(exist=false) 恒为 null，
     * 需经真实列 spuSnapshotId 反查 SPU 快照
     *
     * @param dbProduct 数据库产品行
     * @return 产品编码（查不到返回空串，不影响校验抛出）
     */
    private String resolveDbProductPdCode(BizSupplyPlanProduct dbProduct) {
        if (Objects.isNull(dbProduct.getSpuSnapshotId())) {
            return "";
        }
        BizProductSpuSnapshot snapshot = productSpuSnapshotService.getById(dbProduct.getSpuSnapshotId());
        return Objects.nonNull(snapshot) && Objects.nonNull(snapshot.getPdCode()) ? snapshot.getPdCode() : "";
    }

    /**
     * 编辑数据行内skuList判空处理（拆单新单允许spu行无sku）
     *
     * @param editVo 编辑数据
     */
    private static void normalizeEditVoSkuList(BizSupplyPlanEditVo editVo) {
        if (Objects.isNull(editVo) || CollUtil.isEmpty(editVo.getSupplyPlanProducts())) {
            return;
        }
        editVo.getSupplyPlanProducts().forEach(product -> {
            if (Objects.isNull(product.getSkuList())) {
                product.setSkuList(new ArrayList<>());
            }
        });
    }

    /**
     * 提交
     * 拆单后多张供货计划单聚合出同一张出运计划单，提交/撤回/出运提交/出库回写需要互斥，
     * 外层按源单id加分布式锁（锁在事务外获取、事务提交后释放），内层为原有事务逻辑
     *
     * @param id          供货计划单id
     * @param insertReqVo 提交入参（含供货计划产品明细）
     * @return 是否成功
     */
    public BaseResult<Object> submit(Long id, BizSupplyPlanEditVo insertReqVo) {
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        return BizSourceOrderLockUtil.executeWithSourceLocks(Collections.singletonList(supplyPlanBase.getSourceOrderId()),
                () -> selfService.doSubmit(id, insertReqVo));
    }

    /**
     * 提交事务逻辑（必须通过 selfService 代理调用，勿直接内部调用）
     *
     * @param id          供货计划单id
     * @param insertReqVo 提交数据
     * @return 是否成功
     */
    @OperationPermissionCheck(objClass = BizSupplyPlanBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizSupplyPlanBase.class, ids = "#id", statusColumn = "status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.SUPPLY_PLAN,
            operateType = BizOrderOperateTypeEnum.SUBMIT, ids = "#id")
    public BaseResult<Object> doSubmit(Long id, BizSupplyPlanEditVo insertReqVo) {
        saleQuantityGate.holdPlans(Collections.singletonList(id));

        SecurityUserInfo user = SecurityUtil.getUser();
        normalizeEditVoSkuList(insertReqVo);
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        if (!Objects.equals(supplyPlanBase.getOrgId(), user.getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }
        // 同源计划共享覆盖式占用目标，前一张占用/完成步骤未结束时不能再提交下一张。
        rejectActiveSourceSaga(supplyPlanBase);
        // 基础版组织无 WMS 库存与占用承诺，可占量预检整体跳过，备货方式为库存时不做库存拦截
        boolean saasBaseVersion = SupplyVersionUtil.isSaasBaseVersion(user);
        if (!saasBaseVersion) {
            List<Long> skuPdIdList = supplyPlanReservationRemoteService.insufficientReservableSkuIds(
                    supplyPlanBase, insertReqVo.getSupplyPlanProducts());
            if (CollUtil.isNotEmpty(skuPdIdList)) {
                return BaseResult.ofSuccessWithErrorCodeI18nKey(BusinessCenterErrorCode.E39489, skuPdIdList);
            }
        }
        // 合法性校验
        submitCheckValidity(insertReqVo, supplyPlanBase);
        // 判断产品sku是否被禁用
        checkProductSkuIsEnable(insertReqVo);
        // 系统生成的供货计划制单人为空/系统值，提交时按提交人固化；
        // 先于占用 Saga 登记回填，保证占用节点单据制单人与后续落库的制单人一致
        setPrepare(insertReqVo);
        insertReqVo.setSignPlace(resolveRequestSignPlace());
        BeanUtils.copyProperties(insertReqVo, supplyPlanBase);
        // 提交事务只保存待占用数据；依赖库存成功的业务由 Saga 第二步执行。
        if (!saasBaseVersion && supplyPlanReservationSagaService.registerReserve(
                supplyPlanBase, insertReqVo.getSupplyPlanProducts(), insertReqVo.getSignPlace())) {
            prepareSubmissionAwaitingReserve(supplyPlanBase, insertReqVo, user);
            return BaseResult.ofSuccess();
        }
        // 基础版、纯采购/生产/委外或没有正数占用目标时，直接完成原有业务。
        finishSubmission(supplyPlanBase, insertReqVo, user.getPvId());
        return BaseResult.ofSuccess();
    }

    private String resolveRequestSignPlace() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        return purchaseOrderService.getIpAddr(attributes.getRequest());
    }

    private void rejectActiveSourceSaga(BizSupplyPlanBase plan) {
        List<Long> planIds = list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .select(BizSupplyPlanBase::getId)
                .eq(BizSupplyPlanBase::getOrgId, plan.getOrgId())
                .eq(BizSupplyPlanBase::getSourceOrderId, plan.getSourceOrderId()))
                .stream().map(BizSupplyPlanBase::getId).toList();
        if (sagaCoordinatorService.existsActiveSaga(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), planIds)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }
    }

    private void prepareSubmissionAwaitingReserve(BizSupplyPlanBase plan, BizSupplyPlanEditVo submission,
                                                  SecurityUserInfo user) {
        // 只保存提交输入，不把库存备货提前当作已入库；submitDate 由完成步骤写入。
        updateSkuSnapshotInfo(plan.getId(), submission.getSupplyPlanProducts(), user, false);
        boolean updated = update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getId, plan.getId())
                .eq(BizSupplyPlanBase::getOrgId, plan.getOrgId())
                .eq(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(BizSupplyPlanBase::getSubmitDate, null)
                .set(BizSupplyPlanBase::getInstanceId, submission.getInstanceId())
                .set(BizSupplyPlanBase::getPreparedBy, submission.getPreparedBy())
                .set(BizSupplyPlanBase::getPreparedName, submission.getPreparedName())
                .set(BizSupplyPlanBase::getCooperationBy, submission.getCooperationBy())
                .set(BizSupplyPlanBase::getFollowerId, submission.getFollowerId())
                .set(BizSupplyPlanBase::getRemark, submission.getRemark())
                .set(BizSupplyPlanBase::getUpdateBy, user.getUserId())
                .set(BizSupplyPlanBase::getUpdateTime, new Date()));
        if (!updated) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, plan.getCode());
        }
    }

    /** 库存成功后的本地完成步骤；业务写入与 Saga 步骤成功由同一个事务提交。 */
    @Transactional(rollbackFor = Exception.class)
    public void completeSubmissionAfterReserve(SupplyPlanSubmitContext context) {
        if (!Objects.equals(SecurityUtil.getUser().getOrgId(), context.getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }
        BizSourceOrderLockUtil.executeWithSourceLocks(Collections.singletonList(context.getSourceOrderId()), () -> {
            BizSupplyPlanBase plan = getById(context.getPlanId());
            if (plan == null || !Objects.equals(plan.getOrgId(), context.getOrgId())
                    || !Objects.equals(plan.getSourceOrderId(), context.getSourceOrderId())) {
                throw new ServiceException(BusinessCenterErrorCode.E39471);
            }
            if (Objects.equals(plan.getStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                return;
            }
            if (!Objects.equals(plan.getStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                    || plan.getSubmitDate() != null || context.getSubmission() == null
                    || !PvEnum.checkValue(context.getPvId())) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, plan.getCode());
            }
            // 后台恢复身份不带版本，沿用提交时冻结的版本完成业务，并在退出时恢复线程上下文。
            SecurityUserInfo user = SecurityUtil.getUser();
            SecurityUserInfo original = user.getOriginalUser();
            Long oldPvId = user.getPvId();
            Long oldOriginalPvId = original == null ? null : original.getPvId();
            try {
                user.setPvId(context.getPvId());
                if (original != null) {
                    original.setPvId(context.getPvId());
                }
                finishSubmission(plan, context.getSubmission(), context.getPvId());
            } finally {
                user.setPvId(oldPvId);
                if (original != null) {
                    original.setPvId(oldOriginalPvId);
                }
            }
        });
    }

    /** WMS 明确拒绝且尚无后续业务时，恢复未完成；结果未知不调用本方法。 */
    @Transactional(rollbackFor = Exception.class)
    public void rejectSubmissionAfterReserve(Long planId, Long orgId) {
        BizSupplyPlanBase plan = getById(planId);
        if (plan == null || !Objects.equals(plan.getOrgId(), orgId)) {
            throw new ServiceException(BusinessCenterErrorCode.E39471);
        }
        if (Objects.equals(plan.getStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            return;
        }
        // 已完成的历史单据不能仅凭远端拒绝回退，保留修复闸门供人工核对。
        if (!Objects.equals(plan.getStatus(), BizOrderStatusEnum.EXECUTE.getValue()) || plan.getSubmitDate() != null
                || !update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getId, planId).eq(BizSupplyPlanBase::getOrgId, orgId)
                .eq(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .isNull(BizSupplyPlanBase::getSubmitDate)
                .set(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizSupplyPlanBase::getUpdateTime, new Date()))) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, plan.getCode());
        }
    }

    private void finishSubmission(BizSupplyPlanBase plan, BizSupplyPlanEditVo submission, Long pvId) {
        ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(pvId).name());
        erpService.performBusinessLogic(plan, submission);
        sentAccountAndSplit(plan.getId());
    }

    /**
     * 查看页面提交
     *
     * @param id 供货计划单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> viewSubmit(Long id) {
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        List<BizSupplyPlanProduct> supplyPlanProducts = supplyPlanProductService.getProductBySupplyPlanId(supplyPlanBase.getId());
        BizSupplyPlanEditVo editVo = BeanUtil.copyProperties(supplyPlanBase, BizSupplyPlanEditVo.class);
        editVo.setSupplyPlanProducts(supplyPlanProducts);
        setPrepare(editVo);
        return selfService.submit(id, editVo);
    }


    public void dataProcessing(BizSupplyPlanBase supplyPlanBase, BizSupplyPlanEditVo editVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<BizSupplyPlanProduct> supplyPlanProducts = editVo.getSupplyPlanProducts();
        setSupplyPlanPdInv(supplyPlanProducts);
        LambdaUpdateWrapper<BizSupplyPlanBase> wrapper = new LambdaUpdateWrapper<>();
        if (!BizCommonCheckUtils.isEnableApproval(editVo.getInstanceId())
                && !PcsFlowStateEnum.AGREED.getCode().equals(supplyPlanBase.getFlowStatus())) {
            wrapper.set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.EMPTY.getCode());
        }
        if (Objects.equals(supplyPlanBase.getStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                || (!BizCommonCheckUtils.isEnableApproval(editVo.getInstanceId())
                && !PcsFlowStateEnum.AGREED.getCode().equals(supplyPlanBase.getFlowStatus()))) {
            // 待占用时库存行的 receipt 为 0，库存成功后才在此固化 SKU/SPU 备货入库量。
            updateSkuSnapshotInfo(supplyPlanBase.getId(), supplyPlanProducts, user);
        }
        wrapper.set(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizSupplyPlanBase::getCooperationBy, editVo.getCooperationBy())
                .set(BizSupplyPlanBase::getFollowerId, editVo.getFollowerId())
                .set(BizSupplyPlanBase::getPreparedBy, editVo.getPreparedBy())
                .set(BizSupplyPlanBase::getPreparedName, editVo.getPreparedName())
                .set(BizSupplyPlanBase::getUpdateBy, user.getUserId())
                .set(BizSupplyPlanBase::getUpdateTime, new Date())
                // 拆单排序依赖提交时间：所有版本提交路径统一回写（销售变更按提交时间倒序扣减、库存出库按提交时间正序回写）
                .set(BizSupplyPlanBase::getSubmitDate, new Date())
                .eq(BizSupplyPlanBase::getId, supplyPlanBase.getId())
                .eq(BizSupplyPlanBase::getOrgId, supplyPlanBase.getOrgId())
                .eq(BizSupplyPlanBase::getStatus, supplyPlanBase.getStatus());
        if (CharSequenceUtil.isNotBlank(editVo.getRemark())) {
            wrapper.set(BizSupplyPlanBase::getRemark, editVo.getRemark());
        }
        if (!update(wrapper)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_STATUS_CHANGED, supplyPlanBase.getCode());
        }
        // 更新产品信息
        List<BizSupplyPlanProductSku> planProductSkuList = editVo.getSupplyPlanProducts().stream().flatMap(i -> i.getSkuList().stream()).toList();
        supplyPlanProductSkuService.updateBatchById(planProductSkuList);
    }

    /**
     * 基础版数据处理
     */
    public void basicsDataProcessing(BizSupplyPlanBase supplyPlanBase, BizSupplyPlanEditVo editVo) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        List<BizSupplyPlanProduct> supplyPlanProducts = editVo.getSupplyPlanProducts();
        LambdaUpdateWrapper<BizSupplyPlanBase> wrapper = new LambdaUpdateWrapper<>();
        if (!BizCommonCheckUtils.isEnableApproval(editVo.getInstanceId())
                && !PcsFlowStateEnum.AGREED.getCode().equals(supplyPlanBase.getFlowStatus())) {
            wrapper.set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.EMPTY.getCode());
            // 更新产品sku
            updateSkuSnapshotInfo(supplyPlanBase.getId(), supplyPlanProducts, user);
        }
        wrapper.set(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(BizSupplyPlanBase::getCooperationBy, editVo.getCooperationBy())
                .set(BizSupplyPlanBase::getFollowerId, editVo.getFollowerId())
                .set(BizSupplyPlanBase::getPreparedBy, editVo.getPreparedBy())
                .set(BizSupplyPlanBase::getPreparedName, editVo.getPreparedName())
                .set(BizSupplyPlanBase::getUpdateBy, user.getUserId())
                .set(BizSupplyPlanBase::getUpdateTime, new Date())
                .set(BizSupplyPlanBase::getSubmitDate, new Date())
                .eq(BizSupplyPlanBase::getId, supplyPlanBase.getId());
        if (CharSequenceUtil.isNotBlank(editVo.getRemark())) {
            wrapper.set(BizSupplyPlanBase::getRemark, editVo.getRemark());
        }
        update(wrapper);
        // 更新产品信息
        List<BizSupplyPlanProductSku> planProductSkuList = editVo.getSupplyPlanProducts().stream().flatMap(i -> i.getSkuList().stream()).toList();
        supplyPlanProductSkuService.updateBatchById(planProductSkuList);
    }

    /**
     * 提交后：链上累计已发量计算 + 拆单
     * 1.已提交单的spu已发量是建单时点快照（= 此前各单累计提交量），提交动作不回写本单已发字段，
     *   与出运计划单快照口径一致；链上累计值仅在内存中计算（快照 += 本单sku行提交数量），供拆单新单携带
     * 2.仍有spu未发完（订单量-链上累计已发>0）时拆出新未完成供货计划单，见splitOrder
     *
     * @param supplyPlanId 供货计划单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void sentAccountAndSplit(Long supplyPlanId) {
        saleQuantityGate.holdPlans(Collections.singletonList(supplyPlanId));

        BizSupplyPlanBase supplyPlanBase = checkAndGetById(supplyPlanId);
        // 全字段加载（listBySupplyPlanIds的SQL不含sent/receipt列）
        List<BizSupplyPlanProduct> productList = supplyPlanProductService.getProductBySupplyPlanId(supplyPlanId);
        if (CollUtil.isEmpty(productList)) {
            return;
        }
        // skuList可能为null（整单无sku时handlerSkuInfo提前返回），toMap的value不允许null
        Map<Long, List<BizSupplyPlanProductSku>> skuByProductId = productList.stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getProductId,
                        p -> CollUtil.emptyIfNull(p.getSkuList()), (v1, v2) -> v1));
        List<BizSupplyPlanProduct> remainProducts = new ArrayList<>();
        for (BizSupplyPlanProduct product : productList) {
            List<BizSupplyPlanProductSku> skuList = skuByProductId.getOrDefault(product.getProductId(), Collections.emptyList());
            BigDecimal batchNormal = skuList.stream().map(sku -> AmountUtil.add(sku.getSkuNormalQuantity())).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal batchGiveaway = skuList.stream().map(sku -> AmountUtil.add(sku.getSkuGiveawayQuantity())).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal sentNormal = AmountUtil.add(product.getSentNormalQuantity(), batchNormal);
            BigDecimal sentGiveaway = AmountUtil.add(product.getSentGiveawayQuantity(), batchGiveaway);
            // 已提交单已发字段保持建单时点快照，仅内存累计供拆单新单携带
            product.setSentNormalQuantity(sentNormal);
            product.setSentGiveawayQuantity(sentGiveaway);
            product.setSkuList(skuList);
            // 未发完的spu进入拆单新单
            if (AmountUtil.subtractSevenPlaces(product.getNormalQuantity(), sentNormal).compareTo(BigDecimal.ZERO) > 0
                    || AmountUtil.subtractSevenPlaces(product.getGiveawayQuantity(), sentGiveaway).compareTo(BigDecimal.ZERO) > 0) {
                remainProducts.add(product);
            }
        }
        if (CollUtil.isNotEmpty(remainProducts)) {
            splitOrder(supplyPlanBase, remainProducts);
        }
    }

    /**
     * 供货计划单拆分（提交后仍有未发完spu时调用）
     * 新单：未完成状态、制单人与拆单前一致、挂源单（销售订单/售后单）下；
     * spu行带原订单量与累计已发量（应发=订单-已发自动成立），入库/出库数量归零；
     * sku行按skuPdId去重带下，仅保留sku快照/填充依据，备货方式与全部数量不带；
     * 已发完的spu不带；所有spu发完不会调用本方法
     *
     * @param originBase     被拆供货计划单
     * @param remainProducts 未发完的spu行（含skuList）
     * @return 新供货计划单
     */
    @Transactional(rollbackFor = Exception.class)
    public BizSupplyPlanBase splitOrder(BizSupplyPlanBase originBase, List<BizSupplyPlanProduct> remainProducts) {
        saleQuantityGate.holdPlans(Collections.singletonList(originBase.getId()));

        SecurityUserInfo user = SecurityUtil.getUser();
        BizSupplyPlanBase newBase = new BizSupplyPlanBase();
        BeanUtils.copyProperties(originBase, newBase);
        newBase.setId(IdWorker.getId());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.SUPPLY_PLAN,
                BizSourceBillTypeEnum.SUPPLY_PLAN, newBase.getId(), "", newBase.getOrgId(), newBase.getTenantId());
        newBase.setCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        newBase.setBillDate(new Date());
        newBase.setStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        newBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        newBase.setSubmitDate(null);
        newBase.setInstanceId(null);
        newBase.setOrderFreezeStatus(Boolean.FALSE);
        // 制单人与拆单前的单据保持一致
        newBase.setPreparedBy(originBase.getPreparedBy());
        newBase.setPreparedName(originBase.getPreparedName());
        newBase.setCreateBy(originBase.getCreateBy());
        newBase.setCreateName(originBase.getCreateName());
        newBase.setRemark(null);
        newBase.setCreateTime(new Date());
        newBase.setUpdateTime(new Date());
        newBase.setUpdateBy(user.getUserId());
        newBase.setRemark(originBase.getRemark());
        save(newBase);

        List<BizSupplyPlanProduct> newProducts = new ArrayList<>();
        List<BizSupplyPlanProductSku> newSkus = new ArrayList<>();
        for (BizSupplyPlanProduct remainProduct : remainProducts) {
            BizSupplyPlanProduct newProduct = new BizSupplyPlanProduct();
            BeanUtils.copyProperties(remainProduct, newProduct);
            newProduct.setProductId(IdWorker.getId());
            newProduct.setSupplyPlanId(newBase.getId());
            // 订单量/累计已发量随行带下，入库/出库数量从头开始
            newProduct.setReceiptQuantity(BigDecimal.ZERO);
            newProduct.setNormalOutboundQuantity(BigDecimal.ZERO);
            newProduct.setGiveawayOutboundQuantity(BigDecimal.ZERO);
            newProduct.setSkuList(new ArrayList<>());
            // sku行按skuPdId去重，只保留sku快照/填充依据
            Set<Long> existsSkuPdIds = new HashSet<>();
            for (BizSupplyPlanProductSku originSku : CollUtil.emptyIfNull(remainProduct.getSkuList())) {
                if (Objects.isNull(originSku.getSkuPdId()) || !existsSkuPdIds.add(originSku.getSkuPdId())) {
                    continue;
                }
                BizSupplyPlanProductSku newSku = new BizSupplyPlanProductSku();
                BeanUtils.copyProperties(originSku, newSku);
                newSku.setProductSkuId(IdWorker.getId());
                newSku.setProductId(newProduct.getProductId());
                newSku.setStockUp(null);
                newSku.setSkuNormalQuantity(BigDecimal.ZERO);
                newSku.setSkuGiveawayQuantity(BigDecimal.ZERO);
                newSku.setReceiptQuantity(BigDecimal.ZERO);
                newSku.setNormalOutboundQuantity(BigDecimal.ZERO);
                newSku.setGiveawayOutboundQuantity(BigDecimal.ZERO);
                newSku.setAvailableStock(null);
                newSkus.add(newSku);
                newProduct.getSkuList().add(newSku);
            }
            newProducts.add(newProduct);
        }
        supplyPlanProductService.saveBatch(newProducts);
        if (CollUtil.isNotEmpty(newSkus)) {
            supplyPlanProductSkuService.saveBatch(newSkus);
        }
        // 溯源挂源单（销售订单/售后单）下，与被拆单同级
        orderTraceService.insert(BizSourceBillTypeEnum.SUPPLY_PLAN, newBase.getId(), newBase.getCode(), newBase.getSourceOrderId());
        // 备注传递与generate/出运拆单一致（入参空列表，由溯源自动带上游备注）
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(newBase.getId(), newBase.getCode(), remarks);
        // 制单人已有待供货消息提醒
        if (Objects.nonNull(newBase.getPreparedBy()) && !CommonConstants.SYSTEM_BY.equals(newBase.getPreparedBy())) {
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(Collections.singleton(newBase.getPreparedBy()));
            messagePushParam.setOrgId(newBase.getOrgId());
            messagePushParam.setTenantId(newBase.getTenantId());
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{newBase.getCode()});
            messagePushParam.setBodyParam(bodyParam);
            messagePushParam.setMessageJumpParamVos(
                    messagePushParam.addMessageJump(newBase.getId(), BizSourceBillTypeEnum.SUPPLY_PLAN, newBase.getCode(), newBase.getPreparedBy()));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.PENDING_SUPPLY_PLAN_MSG, messagePushParam);
        }
        log.info("供货计划单拆分完成, 源单:{}, 被拆单:{}, 新单:{}", originBase.getSourceOrderId(), originBase.getId(), newBase.getId());
        return newBase;
    }

    private void checkProductSkuIsEnable(BizSupplyPlanEditVo editVo) {
        normalizeEditVoSkuList(editVo);
        // SPU及SKU数量校验（拆单模型：spu行可以没有sku行）
        if (CollUtil.isEmpty(editVo.getSupplyPlanProducts())) {
            throw new ServiceException(BusinessCenterErrorCode.E39482);
        }
    }

    /**
     * 校验数量是否合法（拆单模型：审批时允许部分发货，只校验不超应发）
     *
     * @param supplyPlanProducts 供货计划单产品信息
     */
    private void checkProductQuantity(List<BizSupplyPlanProduct> supplyPlanProducts) {
        // 从数据库读取当前已发量，不使用前端回传值；关联展示查询没有返回sent字段。
        Set<Long> productIds = supplyPlanProducts.stream().map(BizSupplyPlanProduct::getProductId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, BizSupplyPlanProduct> dbProductMap = CollUtil.isEmpty(productIds)
                ? Collections.emptyMap()
                : supplyPlanProductService.listByIds(productIds).stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getProductId, Function.identity(), (v1, v2) -> v1));
        for (BizSupplyPlanProduct supplyPlanProduct : supplyPlanProducts) {
            BizSupplyPlanProduct dbProduct = dbProductMap.get(supplyPlanProduct.getProductId());
            if (Objects.isNull(dbProduct)) {
                continue;
            }
            List<BizSupplyPlanProductSku> skuList = CollUtil.emptyIfNull(supplyPlanProduct.getSkuList());
            BigDecimal totalPdCount = skuList.stream().map(BizSupplyPlanProductSku::getSkuNormalQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal remainNormal = AmountUtil.subtractSevenPlaces(dbProduct.getNormalQuantity(), dbProduct.getSentNormalQuantity());
            if (totalPdCount.compareTo(remainNormal) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39592, dbProduct.getPdCode());
            }
            BigDecimal totalGiveawayCount = skuList.stream().map(BizSupplyPlanProductSku::getSkuGiveawayQuantity)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal remainGiveaway = AmountUtil.subtractSevenPlaces(dbProduct.getGiveawayQuantity(), dbProduct.getSentGiveawayQuantity());
            if (totalGiveawayCount.compareTo(remainGiveaway) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39592, dbProduct.getPdCode());
            }
        }
    }


    /**
     * 查询历史SKU信息
     *
     * @param pdIds      pdId集合
     * @param customerId 客户id
     * @return 根据PD SPUId 聚合的历史SKU信息
     */
    public Map<Long, List<BizSupplyPlanProductHistoryVo>> getHistorySku(List<Long> pdIds, Long customerId) {
        Long latestSupplierId = supplyPlanProductService.getLatestSupplierId(pdIds, customerId);
        if (Objects.isNull(latestSupplierId)) {
            return Collections.emptyMap();
        }
        List<BizSupplyPlanProductHistoryVo> historyVoList = supplyPlanProductService.getHistoryPdsBySpuId(latestSupplierId);
        Map<Long, List<BizSupplyPlanProductHistoryVo>> productMap = historyVoList.stream().collect(Collectors.groupingBy(BizSupplyPlanProductHistoryVo::getPdId));
        for (Map.Entry<Long, List<BizSupplyPlanProductHistoryVo>> entry : productMap.entrySet()) {
            for (BizSupplyPlanProductHistoryVo historyVo : entry.getValue()) {
                List<BizSupplyPlanProductSkuHistoryVo> skuList = historyVo.getSkuList();
                for (BizSupplyPlanProductSkuHistoryVo bizSupplyPlanProductSkuHistoryVo : historyVo.getSkuList()) {
                    if (skuList.stream().anyMatch(i -> i.getSkuPdId().equals(bizSupplyPlanProductSkuHistoryVo.getSkuPdId()))) {
                        continue;
                    }
                    skuList.add(bizSupplyPlanProductSkuHistoryVo);
                }
                historyVo.setSkuList(skuList);
            }
        }
        return productMap;
    }

    @OperationPermissionCheck(objClass = BizSupplyPlanBase.class, ids = "#id")
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = BizSupplyPlanBase.class, ids = "#id", statusColumn = "status")
    public BaseResult<Object> cancel(Long id) {
        BizSupplyPlanBase supplyPlanBase = checkAndGetById(id);
        if (!(PcsFlowStateEnum.PENDING.getCode().equals(supplyPlanBase.getFlowStatus()) || PcsFlowStateEnum.AGREED.getCode().equals(supplyPlanBase.getFlowStatus()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.SELECTED_DOCUMENTS_DO_NOT_ALLOW_CANCELLATION_OF_AUDIT);
        }
        if (PcsFlowStateEnum.AGREED.getCode().equals(supplyPlanBase.getFlowStatus())) {
            processOperation.backEnd(id);
            BaseResult<Object> cancel = processOperation.disable(id);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        } else {
            BaseResult<Object> cancel = processOperation.cancel(id);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        }
        // 更改审批状态为审批驳回
        update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(BizSupplyPlanBase::getId, id));
        return BaseResult.ofSuccess();
    }

    public BaseResult<List<DownListVo>> petitionerFunnel(BizSupplyPlanReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (CharSequenceUtil.isNotBlank(reqVo.getKeyword())) {
            reqVo.setFuzzyQuerySystemCreate(FuzzyMatcherUtil.isMatchIgnoreSpaces(reqVo.getKeyword(), CommonConstants.SYSTEM_CREATOR));
        }
        List<DownListVo> funnelDatas = baseMapper.petitionerFunnel(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(funnelDatas)) {
            funnelDatas.forEach(i -> {
                if (CommonConstants.SYSTEM_BY.equals(i.getId())) {
                    i.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(funnelDatas);
    }

    /**
     * 基础版订单源单状态更新
     *
     * @param supplyPlanBase 供货单
     * @param status         状态
     */
    public void updateBaseVersionOrderStatus(BizSupplyPlanBase supplyPlanBase, BizOrderStatusEnum status) {
        // 全是库存更新销售订单状态
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(supplyPlanBase.getSourceOrderType())) {
            // 内销订单
            // 更新入库状态
            domesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                    .set(BizDomesticOrderBase::getOrderStatus, status.getValue())
                    .eq(BizDomesticOrderBase::getOrderId, supplyPlanBase.getSourceOrderId()));
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(supplyPlanBase.getSourceOrderType())) {
            // 出口订单
            exportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                    .set(BizExportOrderBase::getDocumentStatus, status.getValue())
                    .eq(BizExportOrderBase::getId, supplyPlanBase.getSourceOrderId()));
        }
    }

    /**
     * 更新入库数量和入库状态
     *
     * @param supplyPlanBase 供货单
     * @param status         入库状态（已废弃：拆单后不能再按当前单备货方式定状态，统一由全口径入库汇总推导）
     */
    public void updateEntryStatusAndSetReceiptQuantity(BizSupplyPlanBase supplyPlanBase,
                                                       WmsEntryStatusEnum status) {
        // 拆单后销售订单入库数量口径 = 源单下全部已提交计划单的"库存备货量（备货即视为入库）+ 非库存行实际入库量"汇总（pdId维度）。
        // 不能只取库存备货行覆盖：会把采购/生产/委外计划单经入库回写累计的 receiptQuantity 冲掉
        final Map<Long, BigDecimal> lockQuantitiesMap =
                supplyPlanAggregateQueryService.sumReceiptByPdId(supplyPlanBase.getSourceOrderId(), Collections.emptyList());
        // 全是库存更新销售订单状态
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(supplyPlanBase.getSourceOrderType())) {
            // 内销订单
            // 更新入库数量
            List<BizDomesticOrderProduct> productsByOrderId =
                    domesticOrderProductService.getProductDetailListByOrderId(supplyPlanBase.getSourceOrderId());
            if (CollUtil.isNotEmpty(productsByOrderId)) {
                productsByOrderId.forEach(i -> i.setReceiptQuantity(lockQuantitiesMap.getOrDefault(i.getPdId(), BigDecimal.ZERO)));
                domesticOrderProductService.updateBatchById(productsByOrderId);
                status = allLinesFullyReceived(productsByOrderId.stream()
                        .map(i -> new BigDecimal[]{i.getCount(), i.getReceiptQuantity()}).toList())
                        ? WmsEntryStatusEnum.IS_ENTRY : WmsEntryStatusEnum.PART_ENTRY;
            }
            // 更新入库状态
            domesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                    .set(BizDomesticOrderBase::getWarehousingStatus, status.getEntryStatus())
                    .eq(BizDomesticOrderBase::getOrderId, supplyPlanBase.getSourceOrderId()));
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(supplyPlanBase.getSourceOrderType())) {
            // 出口订单
            // 更新入库数量
            List<BizExportOrderProduct> productsByOrderId = exportOrderProductService
                    .getProductDetailByExportOrderIds(CollUtil.toList(supplyPlanBase.getSourceOrderId()));
            if (CollUtil.isNotEmpty(productsByOrderId)) {
                productsByOrderId.forEach(i ->
                        i.setReceiptQuantity(lockQuantitiesMap.getOrDefault(i.getPdId(), BigDecimal.ZERO)));
                exportOrderProductService.updateBatchById(productsByOrderId);
                status = allLinesFullyReceived(productsByOrderId.stream()
                        .map(i -> new BigDecimal[]{i.getQuantity(), i.getReceiptQuantity()}).toList())
                        ? WmsEntryStatusEnum.IS_ENTRY : WmsEntryStatusEnum.PART_ENTRY;
            }
            exportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                    .set(BizExportOrderBase::getWarehousingStatus, status.getEntryStatus())
                    .eq(BizExportOrderBase::getId, supplyPlanBase.getSourceOrderId()));
        }
    }

    /**
     * 判断全部行是否已足额入库（入库数量>=销量数量）
     *
     * @param quantityPairs 每行 [销量数量, 入库数量]
     * @return true=全部行入库完成
     */
    private boolean allLinesFullyReceived(List<BigDecimal[]> quantityPairs) {
        for (BigDecimal[] pair : quantityPairs) {
            BigDecimal quantity = Optional.ofNullable(pair[0]).orElse(BigDecimal.ZERO);
            BigDecimal receipt = Optional.ofNullable(pair[1]).orElse(BigDecimal.ZERO);
            if (receipt.compareTo(quantity) < 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * 销售变更后按供货计划单台账重算销售订单的入库数量与入库状态
     * <p>入库数量口径 = 源单下全部已提交计划单spu行的已入库合计（库存备货提交即视为入库 + 采购/生产/委外
     * 入库回写累计），与供货计划单撤回侧同源。不能让订单行沿用自己累加的副本：变更只把产品行的数量列归零、
     * 行本身还在时没有任何回收触发点，旧入库量会一直把"入库数量>=订单数量"撑成恒成立，状态停在已入库。</p>
     * <p>每行下限取已出库量——出库是既成事实，台账被删空也不能把订单行压到出库量以下。</p>
     * <p>必须在版本快照覆盖订单产品行之后调用：覆盖会把快照里变更前的入库量整行写回，先重算等于白算。</p>
     *
     * @param sourceOrderId   销售订单id
     * @param sourceOrderType 销售订单类型
     */
    public void recomputeSaleOrderReceiptAfterChange(Long sourceOrderId, Integer sourceOrderType) {
        Map<Long, BigDecimal> receiptByPdId = supplyPlanAggregateQueryService
                .sumReceiptByPdId(sourceOrderId, Collections.emptyList());
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(sourceOrderType)) {
            List<BizDomesticOrderProduct> products = domesticOrderProductService.list(new LambdaQueryWrapper<BizDomesticOrderProduct>()
                    .eq(BizDomesticOrderProduct::getOrderId, sourceOrderId));
            if (CollUtil.isEmpty(products)) {
                return;
            }
            Map<Long, Long> pdIdBySnapshotId = queryPdIdBySpuSnapshotIds(products.stream()
                    .map(BizDomesticOrderProduct::getSpuSnapshotId).toList());
            products.forEach(product -> product.setReceiptQuantity(receiptFromLedger(
                    receiptByPdId.get(pdIdBySnapshotId.get(product.getSpuSnapshotId())),
                    AmountUtil.add(product.getNormalOutboundQuantity(), product.getGiveawayOutboundQuantity()))));
            domesticOrderProductService.updateBatchById(products);
            domesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                    .set(BizDomesticOrderBase::getWarehousingStatus, entryStatusOf(products.stream()
                            .map(product -> new BigDecimal[]{AmountUtil.add(product.getCount(), product.getGiveawayCount()),
                                    product.getReceiptQuantity()}).toList()).getEntryStatus())
                    .eq(BizDomesticOrderBase::getOrderId, sourceOrderId));
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)) {
            List<BizExportOrderProduct> products = exportOrderProductService.list(new LambdaQueryWrapper<BizExportOrderProduct>()
                    .eq(BizExportOrderProduct::getExportOdId, sourceOrderId));
            if (CollUtil.isEmpty(products)) {
                return;
            }
            Map<Long, Long> pdIdBySnapshotId = queryPdIdBySpuSnapshotIds(products.stream()
                    .map(BizExportOrderProduct::getSpuSnapshotId).toList());
            products.forEach(product -> product.setReceiptQuantity(receiptFromLedger(
                    receiptByPdId.get(pdIdBySnapshotId.get(product.getSpuSnapshotId())),
                    AmountUtil.add(product.getNormalOutboundQuantity(), product.getGiveawayOutboundQuantity()))));
            exportOrderProductService.updateBatchById(products);
            exportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                    .set(BizExportOrderBase::getWarehousingStatus, entryStatusOf(products.stream()
                            .map(product -> new BigDecimal[]{AmountUtil.add(product.getQuantity(), product.getGiveawayCount()),
                                    product.getReceiptQuantity()}).toList()).getEntryStatus())
                    .eq(BizExportOrderBase::getId, sourceOrderId));
        }
    }

    /**
     * 台账入库量落到订单行：台账已不再承载该产品时取下限，有值时同样不得低于下限
     */
    private BigDecimal receiptFromLedger(BigDecimal ledgerReceipt, BigDecimal floor) {
        return Objects.isNull(ledgerReceipt) ? floor : ledgerReceipt.max(floor);
    }

    /**
     * 全口径入库状态：订单量或入库量为0未入库，入库量>=订单量已入库，其余部分入库
     *
     * @param orderAndReceiptPairs 每行 [订单数量(标品+赠品), 入库数量]
     */
    private WmsEntryStatusEnum entryStatusOf(List<BigDecimal[]> orderAndReceiptPairs) {
        BigDecimal totalOrderCount = BigDecimal.ZERO;
        BigDecimal totalReceiptCount = BigDecimal.ZERO;
        for (BigDecimal[] pair : orderAndReceiptPairs) {
            totalOrderCount = totalOrderCount.add(AmountUtil.add(pair[0]));
            totalReceiptCount = totalReceiptCount.add(AmountUtil.add(pair[1]));
        }
        if (totalOrderCount.compareTo(BigDecimal.ZERO) == 0 || totalReceiptCount.compareTo(BigDecimal.ZERO) == 0) {
            return WmsEntryStatusEnum.NO_ENTRY;
        }
        return totalReceiptCount.compareTo(totalOrderCount) >= 0
                ? WmsEntryStatusEnum.IS_ENTRY : WmsEntryStatusEnum.PART_ENTRY;
    }

    /**
     * SPU快照 -> pdId 反查。pdId 在订单产品表上不是表字段，普通查询取到恒为 null，必须经快照转查
     *
     * @param snapshotIds 订单产品行携带的spu快照id
     */
    private Map<Long, Long> queryPdIdBySpuSnapshotIds(List<Long> snapshotIds) {
        List<Long> distinctSnapshotIds = snapshotIds.stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(distinctSnapshotIds)) {
            return Collections.emptyMap();
        }
        return productSpuSnapshotService.queryPdIdBySpuSnapshotIds(distinctSnapshotIds).stream()
                .filter(snapshot -> Objects.nonNull(snapshot.getPdId()))
                .collect(Collectors.toMap(snapshot -> snapshot.getSpuSnapshotId(),
                        snapshot -> snapshot.getPdId(), (v1, v2) -> v1));
    }

    /**
     * 供货计划单物理删除（撤回场景：未完成单、执行中未审核单被删除时调用）
     * 删除内容：产品/产品sku/溯源/备注传递/运输方案/附件关联（不删原件）/主表
     *
     * @param supplyPlanIds 供货计划单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void physicalDeleteSupplyPlans(List<Long> supplyPlanIds) {
        if (CollUtil.isEmpty(supplyPlanIds)) {
            return;
        }
        // 子先母后：sku -> 产品（按 supply_plan_id 级联子查询物理删除）
        supplyPlanProductSkuService.getBaseMapper().physicalDeleteBySupplyPlanIds(supplyPlanIds);
        supplyPlanProductService.getBaseMapper().physicalDeleteBySupplyPlanIds(supplyPlanIds);
        // 溯源：被删单据下游提级为顶级，再删除自身链路
        orderTraceService.updateChildTraceParentId(supplyPlanIds);
        orderTraceService.delete(supplyPlanIds);
        // 备注传递
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(supplyPlanIds, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue());
        // 运输方案
        bizOrderTransPlanService.deleteByBillIds(supplyPlanIds);
        // 附件仅删除与当前单据的关联，保留原件
        sysFileService.deleteFileByObjIds(supplyPlanIds);
        // 主表
        baseMapper.physicalDelete(supplyPlanIds);
    }

    /**
     * 撤回单回退为未完成草稿
     * 单据状态回退（未完成/未提交/提交时间/流程/冻结状态清空）；
     * 已出库（出库数量>0）的sku行删除；spu下sku全删则spu删除；
     * spu剩余行：已发量重置为剩余已提交计划单的Σ提交量、入库/出库量清零，其余数量信息不动
     *
     * @param supplyPlanId 撤回的供货计划单id
     * @param sentByPdId   剩余已提交计划单 pdId -> [Σ标品提交量, Σ赠品提交量]
     */
    @Transactional(rollbackFor = Exception.class)
    public void resetRevokedPlanToDraft(Long supplyPlanId, Map<Long, BigDecimal[]> sentByPdId) {
        update(new LambdaUpdateWrapper<BizSupplyPlanBase>()
                .set(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(BizSupplyPlanBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(BizSupplyPlanBase::getSubmitDate, null)
                .set(BizSupplyPlanBase::getInstanceId, null)
                .set(BizSupplyPlanBase::getOrderFreezeStatus, Boolean.FALSE)
                .eq(BizSupplyPlanBase::getId, supplyPlanId));

        // 必须走join查询：pdId 在父类上是 @TableField(exist=false)，普通查询取不到会导致已发量重置查错key
        List<BizSupplyPlanProduct> products = supplyPlanProductService.listBySupplyPlanIdList(Collections.singletonList(supplyPlanId));
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> productIds = products.stream().map(BizSupplyPlanProduct::getProductId).toList();
        Map<Long, List<BizSupplyPlanProductSku>> skusByProductId = supplyPlanProductSkuService.list(
                        new LambdaQueryWrapper<BizSupplyPlanProductSku>().in(BizSupplyPlanProductSku::getProductId, productIds))
                .stream().collect(Collectors.groupingBy(BizSupplyPlanProductSku::getProductId));
        for (BizSupplyPlanProduct product : products) {
            List<BizSupplyPlanProductSku> skuList = skusByProductId.getOrDefault(product.getProductId(), Collections.emptyList());
            List<BizSupplyPlanProductSku> sentSkus = skuList.stream()
                    .filter(sku -> AmountUtil.add(sku.getNormalOutboundQuantity(), sku.getGiveawayOutboundQuantity())
                            .compareTo(BigDecimal.ZERO) > 0)
                    .toList();
            if (CollUtil.isNotEmpty(sentSkus)) {
                supplyPlanProductSkuService.removeByIds(sentSkus.stream().map(BizSupplyPlanProductSku::getProductSkuId).toList());
            }
            if (CollUtil.isEmpty(skuList) || CollUtil.size(skuList) == sentSkus.size()) {
                // spu下sku全删 -> spu行删除
                supplyPlanProductService.removeById(product.getProductId());
                continue;
            }
            BigDecimal[] sent = sentByPdId.getOrDefault(product.getPdId(), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            supplyPlanProductService.update(new LambdaUpdateWrapper<BizSupplyPlanProduct>()
                    .set(BizSupplyPlanProduct::getSentNormalQuantity, AmountUtil.add(sent[0]))
                    .set(BizSupplyPlanProduct::getSentGiveawayQuantity, AmountUtil.add(sent[1]))
                    .set(BizSupplyPlanProduct::getReceiptQuantity, BigDecimal.ZERO)
                    .set(BizSupplyPlanProduct::getNormalOutboundQuantity, BigDecimal.ZERO)
                    .set(BizSupplyPlanProduct::getGiveawayOutboundQuantity, BigDecimal.ZERO)
                    .eq(BizSupplyPlanProduct::getProductId, product.getProductId()));
            // sku级入库数量同样清零（避免详情/入库回写读到上一轮的旧入库量）
            skuList.stream()
                    .filter(sku -> !sentSkus.contains(sku))
                    .forEach(sku -> supplyPlanProductSkuService.update(new LambdaUpdateWrapper<BizSupplyPlanProductSku>()
                            .set(BizSupplyPlanProductSku::getReceiptQuantity, BigDecimal.ZERO)
                            .eq(BizSupplyPlanProductSku::getProductSkuId, sku.getProductSkuId())));
        }
    }

    /**
     * 撤回场景：将被删除的未完成计划单的产品/sku明细并入保留计划单（保证唯一未完成单信息完整）
     * 仅补保留单缺失的sku行（按pdId+skuPdId去重），数量与备货方式不参与合并
     *
     * @param keepPlanId   保留的计划单id
     * @param mergePlanIds 待删除的计划单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void mergeDraftPlansIntoKeepPlan(Long keepPlanId, List<Long> mergePlanIds) {
        if (CollUtil.isEmpty(mergePlanIds)) {
            return;
        }
        // 必须走join查询：skuPdId 在实体上非表字段，MP普通查询取不到
        List<BizSupplyPlanProduct> keepProducts = supplyPlanProductService.listBySupplyPlanIdList(Collections.singletonList(keepPlanId));
        if (CollUtil.isEmpty(keepProducts)) {
            return;
        }
        Map<Long, BizSupplyPlanProduct> keepProductByPdId = keepProducts.stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getPdId, Function.identity(), (v1, v2) -> v1));
        Set<String> keepSkuKeys = keepProducts.stream()
                .flatMap(product -> CollUtil.emptyIfNull(product.getSkuList()).stream()
                        .map(sku -> product.getProductId() + ":" + sku.getSkuPdId()))
                .collect(Collectors.toSet());
        List<BizSupplyPlanProduct> mergeProducts = supplyPlanProductService.listBySupplyPlanIdList(mergePlanIds);
        if (CollUtil.isEmpty(mergeProducts)) {
            return;
        }
        Map<Long, List<BizSupplyPlanProductSku>> mergeSkuMap = mergeProducts.stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getProductId,
                        product -> CollUtil.emptyIfNull(product.getSkuList()), (v1, v2) -> v1));
        List<BizSupplyPlanProductSku> addSkuList = new ArrayList<>();
        for (BizSupplyPlanProduct mergeProduct : mergeProducts) {
            BizSupplyPlanProduct keepProduct = keepProductByPdId.get(mergeProduct.getPdId());
            if (Objects.isNull(keepProduct)) {
                continue;
            }
            for (BizSupplyPlanProductSku mergeSku : CollUtil.emptyIfNull(mergeSkuMap.get(mergeProduct.getProductId()))) {
                if (Objects.isNull(mergeSku.getSkuPdId())) {
                    continue;
                }
                String key = keepProduct.getProductId() + ":" + mergeSku.getSkuPdId();
                if (!keepSkuKeys.add(key)) {
                    continue;
                }
                BizSupplyPlanProductSku addSku = new BizSupplyPlanProductSku();
                BeanUtils.copyProperties(mergeSku, addSku);
                addSku.setProductSkuId(IdWorker.getId());
                addSku.setProductId(keepProduct.getProductId());
                addSku.setStockUp(null);
                addSku.setSkuNormalQuantity(BigDecimal.ZERO);
                addSku.setSkuGiveawayQuantity(BigDecimal.ZERO);
                addSku.setReceiptQuantity(BigDecimal.ZERO);
                addSku.setNormalOutboundQuantity(BigDecimal.ZERO);
                addSku.setGiveawayOutboundQuantity(BigDecimal.ZERO);
                addSku.setAvailableStock(null);
                addSkuList.add(addSku);
            }
        }
        if (CollUtil.isNotEmpty(addSkuList)) {
            supplyPlanProductSkuService.saveBatch(addSkuList);
        }
    }

    /**
     * 源单下全部已提交计划单的库存备货行数量汇总（pdId -> Σ标品+赠品）
     *
     * @param sourceOrderId 源单id
     * @return pdId -> 库存备货数量
     */
    public Map<Long, BigDecimal> aggregateInventoryQuantitiesByPdId(Long sourceOrderId) {
        Map<Long, BigDecimal> result = new HashMap<>();
        BizSupplyPlanAggregateQueryService.SupplyPlanAggregate aggregate =
                supplyPlanAggregateQueryService.aggregateSubmitted(sourceOrderId);
        for (BizSupplyPlanAggregateQueryService.SkuQuantityAgg agg : aggregate.getSkuQuantityMap().values()) {
            if (!BizPdStockUpEnum.REPERTORY.getStockUp().equals(agg.getStockUp()) || agg.total().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            result.merge(agg.getPdId(), agg.total(), (v1, v2) -> AmountUtil.add(v1, v2));
        }
        return result;
    }

    public Map<String, List<BizSupplyPdList>> selectPdStockUpBySaleIds(List<Long> saleIds) {
        if (CollUtil.isEmpty(saleIds)) {
            return Collections.emptyMap();
        }
        List<BizSupplyPdList> supplyPdLists = baseMapper.selectSupplyPdStockUpBySaleIds(saleIds);
        Set<Long> supplySaleIds = supplyPdLists.stream().map(BizSupplyPdList::getSaleId).collect(Collectors.toSet());
        List<BizSupplyPdList> salePdLists = baseMapper.selectSalePdStockUpBySaleIds(saleIds);
        Map<String, List<BizSupplyPdList>> supplyPdMap = supplyPdLists.stream().collect(Collectors
                .groupingBy(BizSupplyPdList::groupBySalePd));
        for (Long saleId : saleIds) {
            if (!supplySaleIds.contains(saleId)) {
                supplyPdMap.putAll(salePdLists.stream().filter(i -> i.getSaleId().equals(saleId))
                        .collect(Collectors.groupingBy(BizSupplyPdList::groupBySalePd)));
            }
        }
        return supplyPdMap;
    }

    /**
     * 获取流程提交参数
     *
     * @param instanceId     流程实例id
     * @param id             主键
     * @param supplyPlanBase 采购计划
     * @return 流程提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long instanceId, Long id, BizSupplyPlanBase supplyPlanBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(instanceId);
        p.setFormId(id);
        p.setFormCode(supplyPlanBase.getCode());
        p.setPreparedBy(supplyPlanBase.getPreparedBy());
        p.setPreparedName(supplyPlanBase.getPreparedName());
        p.setBillType(BizSourceBillTypeEnum.SUPPLY_PLAN.getValue());
        p.setBizFormData(supplyPlanBase);
        return p;
    }

    /**
     * 判断销售订单是否已经生成过供货计划
     *
     * @param sourceOrderId 订单id
     * @return 是否已经生成过
     */
    public Boolean validSaleOrderHasSupplyPlan(Long sourceOrderId) {
        LambdaQueryWrapper<BizSupplyPlanBase> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizSupplyPlanBase::getSourceOrderId, sourceOrderId);
        List<BizSupplyPlanBase> supplyPlanBaseList = list(wrapper);
        if (CollUtil.isEmpty(supplyPlanBaseList)) {
            // 如果没有供货计划 再查询是否存在采购订单或生产订单
            List<BizPurchaseOrderBase> purchaseOrderBases = purchaseOrderService.getPurchaseBySourceOrderId(sourceOrderId);
            if (CollUtil.isNotEmpty(purchaseOrderBases)) {
                return false;
            }
            // 如果没有供货计划 再查询是否存在采购订单或生产订单
            List<BizProductionOrderBase> productionOrderBases = productionOrderBaseService.getProductionBySourceOrderId(sourceOrderId);
            if (CollUtil.isNotEmpty(productionOrderBases)) {
                return false;
            }
            // 如果没有供货计划 再查询是否存在物流结算单
            List<WmsInvoiceBase> invoiceBases = invoiceService.getInvoiceBySourceOrderId(sourceOrderId, null);
            return !CollUtil.isNotEmpty(invoiceBases);
        }
        return true;
    }

    /**
     * 校验租户是否存在委外订单、生产订单
     * 不存在的话 提交的时候校验不能生成
     *
     * @return 响应  1 数据正常 可以往下走 2 生产订单、委外订单都不存在 3 生产订单不存在 4 委外订单不存在
     */
    public BaseResult<Object> validSubmit(List<Integer> stockUpList) {
        boolean hasProductionOrderMenu = true;
        boolean hasOutsourcingOrderMenu = true;

        // 生产订单
        List<Integer> productionStockUpList = Arrays.asList(BizPdStockUpEnum.REPERTORY_PRODUCTION.getStockUp(), BizPdStockUpEnum.PRODUCTION.getStockUp());
        if (productionStockUpList.stream().anyMatch(stockUpList::contains)) {
            hasProductionOrderMenu = sysRoleMenuService.existsProductionOrderMenu();
        }

        // 委外订单
        List<Integer> outsouceingStockUpList = Arrays.asList(BizPdStockUpEnum.REPERTORY_OUTSOURCING.getStockUp(), BizPdStockUpEnum.OUTSOURCING.getStockUp());
        if (outsouceingStockUpList.stream().anyMatch(stockUpList::contains)) {
            hasOutsourcingOrderMenu = sysRoleMenuService.existsOutsourcingOrderMenu();
        }
        int result;
        if (!hasProductionOrderMenu && !hasOutsourcingOrderMenu) {
            result = 2;
        } else if (!hasProductionOrderMenu) {
            result = 3;
        } else if (!hasOutsourcingOrderMenu) {
            result = 4;
        } else {
            result = 1;
        }
        if (result != 1) {
            return BaseResult.ofSuccess(BusinessCenterErrorCode.E39492);
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<List<DownListVo>> funnelCreator(BizSupplyPlanReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (CharSequenceUtil.isNotBlank(reqVo.getKeyword())) {
            reqVo.setFuzzyQuerySystemCreate(FuzzyMatcherUtil.isMatchIgnoreSpaces(reqVo.getKeyword(), CommonConstants.SYSTEM_CREATOR));
        }
        List<DownListVo> funnelDatas = baseMapper.funnelCreator(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(funnelDatas)) {
            funnelDatas.forEach(i -> {
                if (CommonConstants.SYSTEM_BY.equals(i.getId())) {
                    i.setValue(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                }
            });
        }
        return BaseResult.ofSuccess(funnelDatas);
    }

    public List<DownListVo> funnelCooperation(BizSupplyPlanReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (CharSequenceUtil.isNotBlank(reqVo.getKeyword())) {
            reqVo.setFuzzyQuerySystemCreate(FuzzyMatcherUtil.isMatchIgnoreSpaces(reqVo.getKeyword(), CommonConstants.SYSTEM_CREATOR));
        }
        List<DownListVo> funnelCooperation = baseMapper.funnelCooperation(reqVo);
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(funnelCooperation)) {
            funnelCooperation.forEach(i -> {
                if (CommonConstants.ZERO_LONG.equals(i.getId())) {
                    i.setValue(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return funnelCooperation;
    }

    public BaseResult<Page<SysUser>> follower(BizSupplyPlanReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        if (CharSequenceUtil.isNotBlank(reqVo.getKeyword())) {
            reqVo.setFuzzyQuerySystemCreate(FuzzyMatcherUtil.isMatchIgnoreSpaces(reqVo.getKeyword(), CommonConstants.SYSTEM_CREATOR));
        }
        Page<SysUser> page = baseMapper.follower(reqVo, new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        Locale locale = UserLocaleContextHolder.getLocale();
        if (CollUtil.isNotEmpty(page.getRecords())) {
            page.getRecords().forEach(i -> {
                if (CommonConstants.ZERO_LONG.equals(i.getUserId())) {
                    i.setRealName(i18nConverter.convertConstant(NullDefaultConstants.NULL, locale));
                }
            });
        }
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Object> updateBatchCoordinator(BizSupplyCoordinatorReqVo reqVo) {
        List<Long> result = Lists.newArrayList();
        // 请求缺失编辑类型时返回可读错误，而非空指针500
        if (Objects.isNull(reqVo.getEditType())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39594);
        }
        if (reqVo.getEditType().equals(NumberConstants.ONE)) {
            if (CollUtil.isEmpty(reqVo.getOrderIds())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_CANCEL_VOID_NUMBER_ERROR);
            }
            result.addAll(reqVo.getOrderIds());
        } else {
            BizSupplyPlanReqVo supplyPlanReqVo = reqVo.getReqVo();
            SecurityUserInfo user = SecurityUtil.getUser();
            supplyPlanReqVo.setOrgId(user.getOrgId());
            supplyPlanReqVo.setUserId(user.getUserId());
            if (ObjectUtil.isNotNull(supplyPlanReqVo.getEndTime())) {
                supplyPlanReqVo.setEndTime(DateUtil.endOfDay(supplyPlanReqVo.getEndTime()));
            }
            List<BizSupplyPlanPageVo> supplyPlanPageVoPage = baseMapper.findList(supplyPlanReqVo);
            List<Long> orderIds = supplyPlanPageVoPage.stream().map(BizSupplyPlanPageVo::getId).toList();
            result.addAll(orderIds);
        }
        if (CollUtil.isEmpty(result)) {
            return BaseResult.ofSuccess();
        }

        return QuickSqlUtil.updateBatchCoordinator(baseMapper, result, reqVo.getCooperationBy(), ColumnUtil.getFieldNameToUnderlineCase(BizSupplyPlanBase::getId));
    }

    public List<Long> filterCompleteStatusIds(List<Long> supplyPlanIds) {
        List<BizSupplyPlanBase> bizSupplyPlanBases = baseMapper.selectByIds(supplyPlanIds);
        if (CollUtil.isEmpty(bizSupplyPlanBases)) {
            return Lists.newArrayList();
        }
        return bizSupplyPlanBases.stream()
                .filter(i -> i.getStatus().equals(BizOrderStatusEnum.COMPLETED.getValue()))
                .map(BizSupplyPlanBase::getId).toList();
    }

    public List<Long> getCompletedSupplyPlanPdIds(List<Long> supplyPlanIds) {
        return baseMapper.getCompletedSupplyPlanPdIds(supplyPlanIds);
    }

    /**
     * 设置制单人信息
     *
     * @param bizSupplyPlanBase 供货计划单
     */
    private void setPrepare(BizSupplyPlanEditVo bizSupplyPlanBase) {
        if (Objects.isNull(bizSupplyPlanBase.getPreparedBy()) || Objects.equals(bizSupplyPlanBase.getPreparedBy(), CommonConstants.SYSTEM_BY)) {
            SimpleUserInfo user = SecurityUtil.getSimpleUser();
            bizSupplyPlanBase.setPreparedBy(user.getUserId());
            bizSupplyPlanBase.setPreparedName(user.getRealName());
        }
    }

}
