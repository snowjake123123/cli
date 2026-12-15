package com.huake.erp.wms.service.change;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Sets;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPackingStatusEnum;
import com.huake.erp.business.service.BizAutoGenerationOrderService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.vo.req.change.BizChangeOrderProductReqVo;
import com.huake.erp.business.vo.req.change.BizOrderChangeOrderReqVo;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import com.huake.erp.wms.service.WmsInvoiceProductSkuService;
import com.huake.erp.wms.service.WmsInvoiceQueryService;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.service.WmsInvoiceSourceLockService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 出运计划单变更服务类
 *
 * @author heyangyang
 * @since 2026-03-11
 */

@Service
@Slf4j
public class WmsInvoiceChangeService extends ServiceImpl<WmsInvoiceBaseMapper, WmsInvoiceBase> {

    @Resource
    private WmsInvoiceQueryService wmsInvoiceQueryService;
    @Resource
    private BizAutoGenerationOrderService bizAutoGenerationOrderService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOrderTraceService wmsOrderTraceService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsPackingChangeService packingChangeService;
    @Resource
    private WmsDeclarationDocumentsChangeService declarationDocumentsChangeService;
    @Resource
    private WmsOutboundDeliveryChangeService wmsOutboundDeliveryChangeService;
    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;
    @Resource
    private BizProductSpuSnapshotService bizProductSpuSnapshotService;
    @Resource
    private WmsInvoiceProductSkuService wmsInvoiceProductSkuService;
    @Resource
    private WmsInvoiceSourceLockService wmsInvoiceSourceLockService;

    /**
     * 出运计划单校验是否可以发起变更
     * <p>
     *
     * @param sourceOrderId   源单id
     * @param sourceOrderType 发货单类型
     */
    public void checkOrderChange(Long sourceOrderId, Integer sourceOrderType) throws ServiceException {
        List<WmsInvoiceBase> wmsInvoiceBaseList = getValidInvoiceList(Collections.singletonList(sourceOrderId), sourceOrderType);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }

        // 校验是否存在合并的出运计划单
        if (wmsInvoiceBaseList.stream().anyMatch(WmsInvoiceBase::getIsMerged)) {
            throw new ServiceException(OrderCancelErrorCode.E80600);
        }
    }

    /**
     * 冻结下游
     *
     * @param saleIdSet       销售订单id集合
     * @param sourceOrderType 销售订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Set<Long> saleIdSet, Integer sourceOrderType) {
        log.info("wmsInvoice freezeOrderWithBackward saleId = {} sourceOrderType = {}", saleIdSet, sourceOrderType);
        List<WmsInvoiceBase> wmsInvoiceBaseList = getValidInvoiceList(saleIdSet.stream().toList(), sourceOrderType);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }

        List<Long> invoiceDownstreamIdList = wmsInvoiceQueryService.getInvoiceDownstreamId(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceDownstreamIdList)) {
            Set<Long> invoiceDownstreamIdSet = new HashSet<>(invoiceDownstreamIdList);
            log.info("出运计划单-拣配包装单变更中处理");
            packingChangeService.freezeOrderWithBackward(invoiceDownstreamIdSet);
            log.info("出运计划单-报关单证 变更中处理");
            declarationDocumentsChangeService.freezeOrder(invoiceDownstreamIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        }

        // 冻结出运计划单
        List<Long> invoiceFreezeIdList = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        LambdaUpdateWrapper<WmsInvoiceBase> updateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getOrderFreezeStatus, Boolean.TRUE)
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsInvoiceBase::getInvoiceId, invoiceFreezeIdList);
        update(updateWrapper);
    }

    /**
     * 解冻出运变更单数据
     *
     * @param saleIdSet       销售订单id集合
     * @param sourceOrderType 销售类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Set<Long> saleIdSet, Integer sourceOrderType) {
        log.info("wmsInvoice unfreezeDownstream saleId = {} sourceOrderType = {}", saleIdSet, sourceOrderType);
        List<WmsInvoiceBase> wmsInvoiceBaseList = getValidInvoiceList(saleIdSet.stream().toList(), sourceOrderType);
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }

        List<Long> invoiceDownstreamIdList = wmsInvoiceQueryService.getInvoiceDownstreamId(wmsInvoiceBaseList);
        if (CollUtil.isNotEmpty(invoiceDownstreamIdList)) {
            log.info("拣配包装单变更中处理");
            packingChangeService.unFreezeOrderWithBackward(Sets.newHashSet(invoiceDownstreamIdList));
            log.info("出运计划单-报关单变更中处理");
            declarationDocumentsChangeService.unFreezeOrder(invoiceDownstreamIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue());
        }

        // 冻结出运计划单
        List<Long> invoiceFreezeIdList = wmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        LambdaUpdateWrapper<WmsInvoiceBase> updateWrapper = new LambdaUpdateWrapper<WmsInvoiceBase>()
                .set(WmsInvoiceBase::getOrderFreezeStatus, Boolean.FALSE)
                .set(WmsInvoiceBase::getUpdateTime, System.currentTimeMillis())
                .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsInvoiceBase::getInvoiceId, invoiceFreezeIdList);
        update(updateWrapper);
    }


    /**
     * 出运计划单变更
     * <p>
     * * 1、获取销售订单对应的出运计划单
     * 2、已完成的出运计划单变更产品数量(订单数量，未出运数量等)
     * 3、如果只是单纯的变更金额，则变更信息即可
     * 3、执行中的出运计划单，需要撤回审批
     * 3.1、获取最新执行中的出运计划单的运输方案信息、这个是后续拆单时所需信息
     * 3.2、根据源单信息删除下游单据，删除本单单据
     * 4、未完成的出运计划单做删除操作
     * 5、拆分新的未完成的出运计划单
     * 6、所有变更单据发送变更消息
     *
     * @param invoiceChangeVo     出运计划单变更单
     * @param bizSaleChangeReqVo  业务销售变更参数
     * @param pushList            消息推送收集列表
     * @param param               变更上下文
     * @param registeredByInvoice 本事务已登记冲销 Saga 的单据映射（invoiceId -&gt; sagaId），由前置冲销产出
     */
    @Transactional(rollbackFor = Exception.class)
    public void changeInvoice(BizOrderChangeOrderReqVo invoiceChangeVo,
                              BizSaleChangeReqVo bizSaleChangeReqVo,
                              List<MessagePushParamVo> pushList,
                              BizOrderChangeParamVo param,
                              Map<Long, Long> registeredByInvoice) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        wmsInvoiceSourceLockService.acquire(user.getTenantId(), user.getOrgId(),
                bizSaleChangeReqVo.getSaleOrderType(), bizSaleChangeReqVo.getSaleOrderId());
        changeInvoiceLocked(invoiceChangeVo, bizSaleChangeReqVo, pushList, param, registeredByInvoice);
    }

    private void changeInvoiceLocked(BizOrderChangeOrderReqVo invoiceChangeVo,
                                     BizSaleChangeReqVo bizSaleChangeReqVo,
                                     List<MessagePushParamVo> pushList,
                                     BizOrderChangeParamVo param,
                                     Map<Long, Long> registeredByInvoice) {
        // 出运计划单只锚定本销售订单：queryInvoiceList 按 sale_id 取数，会把同一销售订单名下、源单为售后补发单的
        // 出运计划单一起带进来（其 sale_id 指向原销售订单、source_order_id 指向售后单），这批单与本次变更无关，
        // 不能被撤回审批、删下游或物理删除
        List<WmsInvoiceBase> wmsInvoiceBaseList = getValidInvoiceList(
                Collections.singletonList(bizSaleChangeReqVo.getSaleOrderId()), bizSaleChangeReqVo.getSaleOrderType())
                .stream()
                .filter(invoice -> Objects.equals(invoice.getSourceOrderId(), bizSaleChangeReqVo.getSaleOrderId()))
                .toList();
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }

        // 已完成的出运计划单
        List<WmsInvoiceBase> completedInvoiceBaseList = wmsInvoiceBaseList.stream()
                .filter(invoice -> Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .sorted(Comparator.comparing(WmsInvoiceBase::getCreateTime))
                .toList();

        // 执行中待审核的
        List<WmsInvoiceBase> executingInvoiceBaseList = wmsInvoiceBaseList.stream()
                .filter(invoice -> Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue()) && Objects.equals(invoice.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .toList();

        // 执行中已审核的
        List<WmsInvoiceBase> executingApprovedInvoiceBaseList = wmsInvoiceBaseList.stream()
                .filter(invoice -> Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue()) && PcsFlowStateEnum.agree(invoice.getFlowState()))
                .toList();

        // 执行中的出运计划单
        List<WmsInvoiceBase> exectuingBillStatusInvoiceBaseList = wmsInvoiceBaseList.stream()
                .filter(invoice -> Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .toList();

        // 撤回审核释放库存
        withdrawReviewReleaseInv(executingInvoiceBaseList);

        // 删除下游单据
        removeDownStreamByInvoice(executingApprovedInvoiceBaseList, pushList, param, registeredByInvoice);
        // 弃用历史审批流程
        rollBackAndReleaseInv(executingApprovedInvoiceBaseList);

        // 获取最后一次执行中的出运计划单的运输方案信息
        BizOrderTransPlanCard plan = getLatestExecutingInvoicePlan(exectuingBillStatusInvoiceBaseList, executingApprovedInvoiceBaseList, executingInvoiceBaseList);

        // 删除当前单据数据
        List<WmsInvoiceBase> removeWmsInvoiceBaseList = wmsInvoiceBaseList.stream()
                .filter(invoice -> !Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .toList();

        // 源单下无已完成出运单：按销售订单聚合重建（源单下可能只剩其他未完成单，或需要新建未完成单承载剩余量）
        if (CollUtil.isEmpty(completedInvoiceBaseList)) {
            // 先算后删：重建要在源单下圈出"未发完且有货可发"的产品建单，一个都圈不出时直接跳过建单，
            // 此时若已把未完成单删光，源单下将一张出运单都不剩，整单永久丢失
            // 门禁必须按本分支真实删除范围复算已承载量：这批单删除后不再承载，仍计入会把剩余应发压成负数
            if (bizAutoGenerationOrderService.canRebuildInvoiceBySourceOrder(bizSaleChangeReqVo.getSaleOrderId(),
                    removeWmsInvoiceBaseList)) {
                deleteInvoiceData(removeWmsInvoiceBaseList, pushList, param, registeredByInvoice);
                // 未完成单已整体删除并发过消息，重建返回的被并单理论上为空；防御性兜底：若非空同样补发删除消息
                List<WmsInvoiceBase> rebuildRemoved = bizAutoGenerationOrderService.rebuildInvoiceBySupplyPlans(bizSaleChangeReqVo.getSaleOrderId());
                pushList.addAll(handlerDelPushMsg(rebuildRemoved, param));
            } else {
                log.warn("销售变更后重建门禁未通过，保留原未完成出运计划单不删除, saleOrderId = {}, invoiceIds = {}",
                        bizSaleChangeReqVo.getSaleOrderId(),
                        removeWmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList());
            }
            updatePlan(bizSaleChangeReqVo, plan);
        } else {
            // 构造产品数量
            Map<String, BigDecimal> salePdCountMap = new HashMap<>();
            // 已发货的产品数量(总量、标品、赠品)
            Map<String, BigDecimal> shippedProductMap = new HashMap<>();
            Map<String, BigDecimal> shippedNormalMap = new HashMap<>();
            Map<String, BigDecimal> shippedGiveawayMap = new HashMap<>();
            // 更新已完成的出运计划单的订单数量、货值总额等信息
            updateCompletedInvoice(completedInvoiceBaseList, invoiceChangeVo, salePdCountMap, shippedProductMap, shippedNormalMap, shippedGiveawayMap, pushList, param);
            // 更新已完成的出运计划单下游单据
            updateInvoiceDownstream(completedInvoiceBaseList, salePdCountMap, pushList, param, registeredByInvoice);
            // 重新拆单，需要把未发货的产品拆分进新的出运计划单
            splitOrder(wmsInvoiceBaseList.get(0), invoiceChangeVo, shippedProductMap, shippedNormalMap, shippedGiveawayMap, plan);
            deleteInvoiceData(removeWmsInvoiceBaseList, pushList, param, registeredByInvoice);
        }
        // 出库单调整(下游删除以及修改使用的是同一个方法，导致处理时特殊处理一下)
        wmsOutboundDeliveryChangeService.changeOrder(param.getSourceOrderId(), pushList, param);
    }

    /**
     * 销售变更提交前的出运计划库存前置冲销。
     *
     * <p>供货计划已完成时，必须先按 WMS 实际阶段逆向出库、拣货和分配，目标占用才允许
     * 降到变更后的数量。返回本事务已登记的冲销 Saga 映射，供后续 changeInvoice 链路对
     * 同一批出运计划单幂等复用，避免未提交登记命中活动互斥门禁自锁（44943）。</p>
     *
     * @param saleOrderId   销售订单 ID
     * @param saleOrderType 销售订单类型
     * @return 本事务已登记冲销 Saga 的单据映射（invoiceId -&gt; sagaId）
     */
    public Map<Long, Long> reverseInventoryBeforeSaleChange(Long saleOrderId, Integer saleOrderType) {
        List<WmsInvoiceBase> invoices = getValidInvoiceList(Collections.singletonList(saleOrderId), saleOrderType);
        Map<Long, Long> registeredByInvoice = new HashMap<>();
        if (CollUtil.isNotEmpty(invoices)) {
            wmsInvoiceService.cancelRemoteAllocations(
                    invoices.stream().map(WmsInvoiceBase::getInvoiceId).toList(), registeredByInvoice);
        }
        return registeredByInvoice;
    }

    /**
     * 供货计划单被变更收口物理删除后的出运计划单清理。
     *
     * <p>出运计划单按销售订单聚合、与供货计划单没有外键关联，计划单侧把行删空时它不会自行消失；
     * {@code changeInvoice} 的重建门禁又跑在计划单主单物理删除之前，看不到"支撑已消失"，只能由收口在此补删。
     * 口径与供货计划单撤回一致：源单下不再有已提交计划单承载可用产品时，出运计划单不再存在，
     * 但只清非已完成单——已完成单承载历史出库事实，由 changeInvoice 的数量同步链路维护。</p>
     *
     * <p>删除复用变更链路既有动作（库存冲销 + 物理删单 + 删除消息）；审批流取消与下游拣配/报关清理
     * 已由 {@code changeInvoice} 在门禁判定前完成，此处不重复处理。调用方须已持有出运来源锁
     * （变更主链路的 {@code changeInvoice} 已获取，收口与之同事务同线程）。</p>
     *
     * <p>运输方案随单删除（{@code physicalDelete} 按 billId 清方案），不归位回销售订单：
     * 与变更链路既有删单口径一致，重建出运单时按聚合重新填写。</p>
     *
     * @param saleOrderId           销售订单id
     * @param saleOrderType         销售订单类型
     * @param pushList              消息推送收集列表
     * @param param                 变更上下文
     * @param registeredByInvoice   本事务已登记冲销 Saga 的单据映射，重复登记会命中活动互斥门禁自锁
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeInvoiceAfterSupplyPlanDeleted(Long saleOrderId, Integer saleOrderType,
                                                    List<MessagePushParamVo> pushList, BizOrderChangeParamVo param,
                                                    Map<Long, Long> registeredByInvoice) {
        // 补删没有重建门禁兜底，取数必须收窄到源单即本销售订单：queryInvoiceList 按 sale_id 取数，
        // 会把同一销售订单名下、源单为售后补发单的出运单一起带进来（其 sale_id 指向原销售订单、source_order_id 指向售后单），
        // 这批单承载的是售后补发需求，与本次供货计划单删除无关，误删后不会有任何链路重建它们
        List<WmsInvoiceBase> removeInvoiceBaseList = getValidInvoiceList(Collections.singletonList(saleOrderId), saleOrderType)
                .stream()
                .filter(invoice -> Objects.equals(invoice.getSourceOrderId(), saleOrderId))
                .filter(invoice -> !Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .toList();
        if (CollUtil.isEmpty(removeInvoiceBaseList)) {
            return;
        }
        log.info("已提交供货计划单不再有可用产品，删除失去支撑的出运计划单, saleOrderId = {}, invoiceIds = {}",
                saleOrderId, removeInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList());
        deleteInvoiceData(removeInvoiceBaseList, pushList, param, registeredByInvoice);
    }

    /**
     * 更新已完成出运计划的下游单据，门禁排除本事务登记的前置冲销 Saga。
     *
     * @param completedInvoiceBaseList 已完成的出运计划单
     * @param salePdCountMap 变更后的销售产品数量
     * @param pushList 消息推送收集列表
     * @param param 变更上下文
     * @param registeredByInvoice 本事务已登记冲销 Saga 的单据映射
     */
    private void updateInvoiceDownstream(List<WmsInvoiceBase> completedInvoiceBaseList,
                                         Map<String, BigDecimal> salePdCountMap,
                                         List<MessagePushParamVo> pushList,
                                         BizOrderChangeParamVo param,
                                         Map<Long, Long> registeredByInvoice) {
        List<Long> updateDownStreamInvoiceIdList = completedInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        if (CollUtil.isEmpty(updateDownStreamInvoiceIdList)) {
            return;
        }
        // 已完成单据也可能已登记前置冲销，拣配门禁只排除本事务登记的实例。
        packingChangeService.changeOrderForSaleChange(updateDownStreamInvoiceIdList, salePdCountMap, pushList, param,
                List.copyOf(registeredByInvoice.values()));
        // 修改报关单证
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(param.getSourceOrderType())) {
            declarationDocumentsChangeService.changeOrderForSaleChange(updateDownStreamInvoiceIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), param);
        }
    }

    /**
     * 获取最后一次执行中的出运计划单的运输方案信息
     *
     * @param executingInvoiceBaseList         已完成的出运计划单
     * @param executingApprovedInvoiceBaseList 执行中的已审核的出运计划单
     * @param executingPendingInvoiceBaseList  执行中的待审核的出运计划单
     * @return 执行中的运输方案信息
     */
    private BizOrderTransPlanCard getLatestExecutingInvoicePlan(List<WmsInvoiceBase> executingInvoiceBaseList,
                                                                List<WmsInvoiceBase> executingApprovedInvoiceBaseList,
                                                                List<WmsInvoiceBase> executingPendingInvoiceBaseList) {
        if (CollUtil.isEmpty(executingInvoiceBaseList) && CollUtil.isEmpty(executingApprovedInvoiceBaseList) && CollUtil.isEmpty(executingPendingInvoiceBaseList)) {
            return null;
        }

        // 获取执行中的待审核的出运计划单
        if (CollUtil.isNotEmpty(executingPendingInvoiceBaseList)) {
            WmsInvoiceBase wmsInvoiceBase = executingPendingInvoiceBaseList.stream().max(Comparator.comparing(WmsInvoiceBase::getCreateTime)).orElse(null);
            return bizOrderTransPlanService.getTransPlanByBillId(Objects.requireNonNull(wmsInvoiceBase).getInvoiceId());
        }

        // 获取执行中的已审核的出运计划单
        if (CollUtil.isNotEmpty(executingApprovedInvoiceBaseList)) {
            WmsInvoiceBase wmsInvoiceBase = executingApprovedInvoiceBaseList.stream().max(Comparator.comparing(WmsInvoiceBase::getCreateTime)).orElse(null);
            return bizOrderTransPlanService.getTransPlanByBillId(Objects.requireNonNull(wmsInvoiceBase).getInvoiceId());
        }

        // 已完成的出运计划单
        if (CollUtil.isNotEmpty(executingInvoiceBaseList)) {
            WmsInvoiceBase wmsInvoiceBase = executingInvoiceBaseList.stream().max(Comparator.comparing(WmsInvoiceBase::getCreateTime)).orElse(null);
            return bizOrderTransPlanService.getTransPlanByBillId(Objects.requireNonNull(wmsInvoiceBase).getInvoiceId());
        }
        return null;
    }

    /**
     * 撤回审批 + 释放库存
     *
     * @param executingInvoiceBaseList 执行中的待审核的出运计划单
     */
    private void withdrawReviewReleaseInv(List<WmsInvoiceBase> executingInvoiceBaseList) {
        if (CollUtil.isEmpty(executingInvoiceBaseList)) {
            return;
        }
        executingInvoiceBaseList.forEach(invoice -> {
            //取消审核
            processOperation.cancel(invoice.getInvoiceId());
        });
    }

    /**
     * 弃用历史审批流程
     *
     * @param executingApprovedInvoiceBaseList 执行中的已审核的出运计划单
     */
    private void rollBackAndReleaseInv(List<WmsInvoiceBase> executingApprovedInvoiceBaseList) {
        if (CollUtil.isEmpty(executingApprovedInvoiceBaseList)) {
            return;
        }

        executingApprovedInvoiceBaseList.forEach(invoice -> {
            // 弃用历史审批流程
            processOperation.disable(invoice.getInvoiceId());
        });

    }

    /**
     * 删除下游单据
     *
     * @param executingApprovedInvoiceBaseList 执行中的已审核的出运计划单
     * @param registeredByInvoice              本事务已登记冲销 Saga 的单据映射，前置冲销登记过的单据跳过重复登记
     */
    private void removeDownStreamByInvoice(List<WmsInvoiceBase> executingApprovedInvoiceBaseList,
                                           List<MessagePushParamVo> pushList,
                                           BizOrderChangeParamVo param,
                                           Map<Long, Long> registeredByInvoice) {
        List<Long> removeDownStreamInvoiceIdList = executingApprovedInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        if (CollUtil.isEmpty(removeDownStreamInvoiceIdList)) {
            return;
        }
        // 先登记冲销 Saga 后删除拣配单：门禁须排除本事务登记的实例（含前置冲销登记的），否则自锁
        List<Long> revokeSagaIds = wmsInvoiceService.cancelRemoteAllocations(removeDownStreamInvoiceIdList, registeredByInvoice);
        // 删除拣配包装单信息
        packingChangeService.removeOrderForSaleChange(removeDownStreamInvoiceIdList, pushList, param, revokeSagaIds);

        // 删除报关单证数据
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(param.getSourceOrderType())) {
            declarationDocumentsChangeService.removeOrderForSaleChange(removeDownStreamInvoiceIdList, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), pushList, param);
        }

    }

    /**
     * 删除出运计划单数据
     *
     * @param removeWmsInvoiceBaseList 要删除的出运计划单数据
     * @param pushList                 发送消息
     * @param param                    变更信息
     * @param registeredByInvoice      本事务已登记冲销 Saga 的单据映射，前置冲销登记过的单据跳过重复登记
     */
    public void deleteInvoiceData(List<WmsInvoiceBase> removeWmsInvoiceBaseList, List<MessagePushParamVo> pushList,
                                  BizOrderChangeParamVo param, Map<Long, Long> registeredByInvoice) {
        if (CollUtil.isEmpty(removeWmsInvoiceBaseList)) {
            return;
        }
        List<Long> removeInvoiceIdList = removeWmsInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        wmsInvoiceService.cancelRemoteAllocations(removeInvoiceIdList, registeredByInvoice);
        // 删除出运计划单
        wmsInvoiceService.physicalDelete(removeInvoiceIdList);
        // 发送删除的消息
        pushList.addAll(handlerDelPushMsg(removeWmsInvoiceBaseList, param));
    }

    /**
     * 批量更新已完成的出运计划单
     *
     * @param completedInvoiceBaseList 已完成的出运计划单
     * @param changeOrderReqVo         变更的出运计划单信息
     * @param salePdCountMap           变更后的产品总量(标品+赠品)
     * @param shippedProductMap        已发货的产品数量(总量)
     * @param shippedNormalMap         已发货的标品数量
     * @param shippedGiveawayMap       已发货的赠品数量
     * @param pushList                 发送消息
     * @param param                    变更信息
     */
    private void updateCompletedInvoice(List<WmsInvoiceBase> completedInvoiceBaseList, BizOrderChangeOrderReqVo changeOrderReqVo,
                                        Map<String, BigDecimal> salePdCountMap, Map<String, BigDecimal> shippedProductMap,
                                        Map<String, BigDecimal> shippedNormalMap, Map<String, BigDecimal> shippedGiveawayMap,
                                        List<MessagePushParamVo> pushList, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(completedInvoiceBaseList)) {
            return;
        }

        List<Long> completedInvoiceIdList = completedInvoiceBaseList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        // 数据库产品数据
        List<WmsInvoiceProduct> wmsInvoiceProducts = wmsInvoiceProductService.queryByOrderIds(completedInvoiceIdList);
        Map<Long, List<WmsInvoiceProduct>> invoiceProductMap = wmsInvoiceProducts.stream().collect(Collectors.groupingBy(WmsInvoiceProduct::getInvoiceId));
        // 需要删除的数据
        List<Long> removeProductIdList = Lists.newArrayList();
        List<Long> removeProductSkuIdList = Lists.newArrayList();
        // 需要更改的出运计划单信息
        List<WmsInvoiceBase> updateInvoiceBatch = Lists.newArrayList();
        // 需要更改的出运计划单产品信息
        List<WmsInvoiceProduct> updateInvoiceProductBatch = Lists.newArrayList();
        List<WmsInvoiceProductSku> updateInvoiceProductSkuBatch = Lists.newArrayList();

        // 要更改的产品信息
        Map<String, BizChangeOrderProductReqVo> changeProductMap = changeOrderReqVo.getOrderChangeOrderDetailList()
                .stream().collect(Collectors.toMap(BizChangeOrderProductReqVo::getSkuStockUpKey, Function.identity()));

        // 修改产品的数量以及价格
        for (WmsInvoiceBase wmsInvoiceBase : completedInvoiceBaseList) {
            List<WmsInvoiceProduct> invoiceProductList = invoiceProductMap.get(wmsInvoiceBase.getInvoiceId());
            for (WmsInvoiceProduct wmsInvoiceProduct : invoiceProductList) {
                BigDecimal pdSalePrice = wmsInvoiceProduct.getPrice();
                List<WmsInvoiceProductSku> skuList = wmsInvoiceProduct.getSkuList();
                for (WmsInvoiceProductSku wmsInvoiceProductSku : skuList) {
                    String stockUpKey = wmsInvoiceProductSku.getSkuStockUpKey();
                    BigDecimal sentCount = shippedProductMap.getOrDefault(stockUpKey, BigDecimal.ZERO);
                    BigDecimal sentNormalCount = shippedNormalMap.getOrDefault(stockUpKey, BigDecimal.ZERO);
                    BigDecimal sentGiveawayCount = shippedGiveawayMap.getOrDefault(stockUpKey, BigDecimal.ZERO);
                    // 增加发货数量：已完成单按实际出库（标品+赠品）累计，未发货部分随变更退回新单应发；
                    // 实际出库为空的历史单退回计划口径，避免把整单释放成剩余应发
                    BigDecimal carriedSent = AmountUtil.add(wmsInvoiceProductSku.getNormalQuantity(),
                            wmsInvoiceProductSku.getGiveawayQuantity());
                    BigDecimal carriedNormal = wmsInvoiceProductSku.getNormalQuantity();
                    BigDecimal carriedGiveaway = wmsInvoiceProductSku.getGiveawayQuantity();
                    if (carriedSent.compareTo(BigDecimal.ZERO) <= 0) {
                        carriedSent = AmountUtil.add(wmsInvoiceProductSku.getDirectDeliveryNum(),
                                wmsInvoiceProductSku.getNonDirectDeliveryNum());
                        if (carriedSent.compareTo(BigDecimal.ZERO) <= 0) {
                            carriedSent = AmountUtil.add(wmsInvoiceProductSku.getSkuPlannedShipmentCount());
                        }
                        carriedNormal = carriedSent.min(AmountUtil.add(wmsInvoiceProductSku.getSkuNormalQuantity()));
                        carriedGiveaway = AmountUtil.subtract(carriedSent, carriedNormal);
                    }
                    shippedProductMap.put(stockUpKey, AmountUtil.add(sentCount, carriedSent));
                    shippedNormalMap.put(stockUpKey, AmountUtil.add(sentNormalCount, carriedNormal));
                    shippedGiveawayMap.put(stockUpKey, AmountUtil.add(sentGiveawayCount, carriedGiveaway));
                    String salePdIdStr = CharSequenceUtil.join(":", wmsInvoiceProduct.getSaleId(), wmsInvoiceProductSku.getSkuPdId(), wmsInvoiceProductSku.getStockUp());
                    BizChangeOrderProductReqVo productReqVo = changeProductMap.get(stockUpKey);
                    // 变更明细按供货计划单聚合桶全量下发，取不到说明该备货桶在计划侧已不存在（非本次变更产生），
                    // 数量维持原值，多余行由出运重建链路统一清理
                    if (Objects.isNull(productReqVo)) {
                        continue;
                    }
                    pdSalePrice = productReqVo.getPdPrice();
                    // 标品数量与赠品数量都为0时删除该sku
                    if (AmountUtil.add(productReqVo.getNormalQuantity(), productReqVo.getGiveawayQuantity()).compareTo(BigDecimal.ZERO) == 0) {
                        removeProductSkuIdList.add(wmsInvoiceProductSku.getInvoiceProductSkuId());
                        continue;
                    }
                    // 数量口径采用 release v5.20.0 标品/赠品拆分模型
                    salePdCountMap.put(salePdIdStr, AmountUtil.add(productReqVo.getNormalQuantity(), productReqVo.getGiveawayQuantity()));
                    wmsInvoiceProductSku.setSkuNormalQuantity(productReqVo.getNormalQuantity());
                    wmsInvoiceProductSku.setSkuGiveawayQuantity(productReqVo.getGiveawayQuantity());
                    // 历史已发沿用本单快照，逐单累计的承接量只供新拆单计算余量。
                    BigDecimal orderNum = AmountUtil.add(wmsInvoiceProductSku.getSkuNormalQuantity(), wmsInvoiceProductSku.getSkuGiveawayQuantity());
                    wmsInvoiceProductSku.setSkuShouldBeCount(orderNum.subtract(AmountUtil.add(wmsInvoiceProductSku.getSkuSentCount()))
                            .max(BigDecimal.ZERO));
                    wmsInvoiceProductSku.setAmount(settingAmountFormat(wmsInvoiceProductSku.getSkuPlannedShipmentCount().multiply(productReqVo.getPdPrice())));
                    wmsInvoiceProductSku.setBcAmount(convertCurrencySafely(wmsInvoiceBase.getCurrencyName(), wmsInvoiceProductSku.getAmount()));
                    updateInvoiceProductSkuBatch.add(wmsInvoiceProductSku);
                }

                List<WmsInvoiceProductSku> existsProductSku = skuList.stream().filter(sku -> !removeProductSkuIdList.contains(sku.getInvoiceProductSkuId())).toList();
                if (CollUtil.isEmpty(existsProductSku)) {
                    removeProductIdList.add(wmsInvoiceProduct.getInvoiceProductId());
                    continue;
                }
                // 产品总量 = sku标品数量 + sku赠品数量
                BigDecimal productOrderNum = existsProductSku.stream().map(sku -> AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity())).reduce(BigDecimal.ZERO, BigDecimal::add);
                wmsInvoiceProduct.setOrderNum(productOrderNum);
                wmsInvoiceProduct.setPrice(pdSalePrice);

                // 计算产品的价格
                BigDecimal amount = existsProductSku.stream().map(WmsInvoiceProductSku::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                wmsInvoiceProduct.setAmount(amount);
                wmsInvoiceProduct.setBcAmount(convertCurrencySafely(wmsInvoiceBase.getCurrencyName(), amount));
                updateInvoiceProductBatch.add(wmsInvoiceProduct);

            }
            List<WmsInvoiceProduct> existsProduct = invoiceProductList.stream().filter(product -> !removeProductIdList.contains(product.getInvoiceProductId())).toList();
            BigDecimal amount = existsProduct.stream().map(WmsInvoiceProduct::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 更新货值总额信息
            wmsInvoiceBase.setAmount(amount);
            wmsInvoiceBase.setBcAmount(convertCurrencySafely(wmsInvoiceBase.getCurrencyName(), amount));
            updateInvoiceBatch.add(wmsInvoiceBase);
        }
        // 更新出运计划单产品信息
        if (CollUtil.isNotEmpty(updateInvoiceProductBatch)) {
            wmsInvoiceProductService.updateBatchById(updateInvoiceProductBatch);
        }
        // 更新产品sku信息
        if (CollUtil.isNotEmpty(updateInvoiceProductSkuBatch)) {
            wmsInvoiceProductSkuService.updateBatchById(updateInvoiceProductSkuBatch);
        }
        // 删除产品信息
        if (CollUtil.isNotEmpty(removeProductIdList)) {
            wmsInvoiceProductService.removeByIds(removeProductIdList);
        }
        // 删除产品sku信息
        if (CollUtil.isNotEmpty(removeProductSkuIdList)) {
            wmsInvoiceProductSkuService.removeByIds(removeProductSkuIdList);
        }

        this.updateBatchById(updateInvoiceBatch);
        // 组装变更的出运计划单的消息
        pushList.addAll(handlerChangePushMsg(updateInvoiceBatch, param));
    }

    /**
     * 币别为空时跳过汇率换算,直接返回原金额
     * 售后服务单流转生成的存量出运计划单可能无币别,直接换算会报"请输入币别";
     * 此类单据重新保存时已按源销售订单回填币别,此处仅防御未回填单据直接走变更的场景
     *
     * @param currencyName 币别名称
     * @param amount       原币金额
     * @return 本位币金额,币别为空时返回原金额
     */
    private BigDecimal convertCurrencySafely(String currencyName, BigDecimal amount) {
        if (StringUtils.isBlank(currencyName)) {
            return amount;
        }
        return CurrencyRateConvertUtil.convert(currencyName, amount);
    }

    /**
     * 拆单处理
     *
     * @param base               最新的出运计划单信息
     * @param invoiceChangeVo    要变更的出运计划单信息
     * @param shippedProductMap  已发货的产品数量(总量)
     * @param shippedNormalMap   已发货的标品数量
     * @param shippedGiveawayMap 已发货的赠品数量
     * @param plan               最新执行中的运输方案
     */
    private void splitOrder(WmsInvoiceBase base, BizOrderChangeOrderReqVo invoiceChangeVo, Map<String, BigDecimal> shippedProductMap,
                            Map<String, BigDecimal> shippedNormalMap, Map<String, BigDecimal> shippedGiveawayMap,
                            BizOrderTransPlanCard plan) {
        // 校验是否存在需要发货的数量(标品、赠品任一存在剩余) 表示全部已发货 无需生成新的出运计划单
        List<BizChangeOrderProductReqVo> insertProductList = invoiceChangeVo.getOrderChangeOrderDetailList().stream()
                .filter(detail -> remainingNormalQuantity(detail, shippedNormalMap).compareTo(BigDecimal.ZERO) > 0
                        || remainingGiveawayQuantity(detail, shippedGiveawayMap).compareTo(BigDecimal.ZERO) > 0)
                .toList();
        if (CollUtil.isEmpty(insertProductList)) {
            return;
        }

        // 存在应发数量>0的产品, 拆单
        Long time = System.currentTimeMillis();
        // 新出运计划单
        WmsInvoiceBase newBase = BeanUtil.copyProperties(base, WmsInvoiceBase.class);
        newBase.setInvoiceId(IdWorker.getId());
        newBase.setInvoiceType(BizOrderRelateTypeEnum.NORMAL.getValue());
        newBase.setIsMerged(false);
        newBase.setParentId(NumberConstants.LONG_ZERO);
        newBase.setInstanceId(NumberConstants.LONG_ZERO);
        newBase.setBillCode(wmsInvoiceService.getCode(newBase.getInvoiceId(), StringUtils.EMPTY, base.getOrgId(), base.getTenantId()));
        newBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        newBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        newBase.setPackingStatus(BizPackingStatusEnum.UN_COMPLETED.getValue());
        newBase.setShipmentStatus(WmsShipmentStatusEnum.NO_OUTBOUND.getStatus());
        newBase.setCreateBy(CommonConstants.SYSTEM_BY);

        newBase.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, UserLocaleContextHolder.getLocale()));


        newBase.setCreateTime(time);
        newBase.setIsFirst(false);
        newBase.setUpdateBy(CommonConstants.SYSTEM_BY);
        newBase.setUpdateTime(time);

        // 获取出运计划单产品模板：按销售订单聚合构建（出运单与供货计划单无关联，不能依赖单张计划单）
        Map<Long, WmsInvoiceProduct> wmsInvoiceProductMap =
                bizAutoGenerationOrderService.buildInvoiceProductTemplateMap(invoiceChangeVo.getSourceOrderId());
        // 产品信息
        List<WmsInvoiceProduct> pdList = Lists.newArrayList();
        for (BizChangeOrderProductReqVo changeOrderProductReqVo : insertProductList) {
            // y已存在产品信息，故此无需新增
            WmsInvoiceProduct wmsInvoiceProduct = pdList.stream().filter(p -> p.getPdId().equals(changeOrderProductReqVo.getPdId())).findFirst().orElse(null);
            WmsInvoiceProduct existsInvoiceProduct = wmsInvoiceProductMap.get(changeOrderProductReqVo.getPdId());
            List<WmsInvoiceProductSku> pdSkuList = Objects.isNull(wmsInvoiceProduct) ? Lists.newArrayList() : wmsInvoiceProduct.getSkuList();
            if (Objects.isNull(wmsInvoiceProduct)) {
                wmsInvoiceProduct = new WmsInvoiceProduct();
                BeanUtils.copyProperties(existsInvoiceProduct, wmsInvoiceProduct);
                wmsInvoiceProduct.setInvoiceProductId(IdWorker.getId());
                wmsInvoiceProduct.setSourceInvoiceId(newBase.getInvoiceId());
                wmsInvoiceProduct.setPrice(changeOrderProductReqVo.getPdPrice());
                wmsInvoiceProduct.setSkuList(pdSkuList);
                pdList.add(wmsInvoiceProduct);
            }

            // 设置sku的原有信息
            Map<String, WmsInvoiceProductSku> skuMap = existsInvoiceProduct.getSkuList().stream().collect(Collectors.toMap(WmsInvoiceProductSku::getSkuStockUpKey, Function.identity()));
            WmsInvoiceProductSku sku = skuMap.get(changeOrderProductReqVo.getSkuStockUpKey());

            WmsInvoiceProductSku wmsInvoiceProductSku = new WmsInvoiceProductSku();
            BeanUtils.copyProperties(sku, wmsInvoiceProductSku);
            wmsInvoiceProductSku.setInvoiceProductId(wmsInvoiceProduct.getInvoiceProductId());
//            wmsInvoiceProductSku.setSkuOrderNum(changeOrderProductReqVo.getPdCount());
            String stockUpKey = changeOrderProductReqVo.getSkuStockUpKey();
            // 标品数量、赠品数量取变更后的总量(供货计划单调整后的数量)，已发货部分记录在已发数量字段中
            wmsInvoiceProductSku.setSkuNormalQuantity(AmountUtil.add(changeOrderProductReqVo.getNormalQuantity()));
            wmsInvoiceProductSku.setSkuGiveawayQuantity(AmountUtil.add(changeOrderProductReqVo.getGiveawayQuantity()));
            wmsInvoiceProductSku.setSkuSentCount(shippedProductMap.getOrDefault(stockUpKey, BigDecimal.ZERO));
            wmsInvoiceProductSku.setSkuSentNormalQuantity(shippedNormalMap.getOrDefault(stockUpKey, BigDecimal.ZERO));
            wmsInvoiceProductSku.setSkuSentGiveawayQuantity(shippedGiveawayMap.getOrDefault(stockUpKey, BigDecimal.ZERO));
            // 应发数量 = 变更后总量 - 已发数量(标品、赠品分别扣减，不小于0)
            BigDecimal remainingNormal = remainingNormalQuantity(changeOrderProductReqVo, shippedNormalMap);
            BigDecimal remainingGiveaway = remainingGiveawayQuantity(changeOrderProductReqVo, shippedGiveawayMap);
            wmsInvoiceService.setNumber(AmountUtil.add(remainingNormal, remainingGiveaway), wmsInvoiceProductSku);
            wmsInvoiceProductSku.setAmount(BigDecimal.ZERO);
            wmsInvoiceProductSku.setBcAmount(BigDecimal.ZERO);
            pdSkuList.add(wmsInvoiceProductSku);
        }

        // 设置产品的信息(总量 = sku标品数量 + sku赠品数量)
        pdList.forEach(product -> {
            BigDecimal orderNum = product.getSkuList().stream().map(sku -> AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity())).reduce(BigDecimal.ZERO, BigDecimal::add);
            product.setOrderNum(orderNum);
        });

        // 设置货值总金额
        newBase.setAmount(BigDecimal.ZERO);
        baseMapper.insert(newBase);

        // 增加产品批量信息
        wmsInvoiceProductService.saveBatch(pdList);

        // 增加产品sku批量信息
        List<WmsInvoiceProductSku> pdSkuList = pdList.stream().flatMap(pd -> pd.getSkuList().stream()).collect(Collectors.toList());
        wmsInvoiceProductSkuService.saveBatch(pdSkuList);

        // 生成订单溯源记录 需要查询绑定数量 需要提起啊
        wmsOrderTraceService.insert(BizSourceBillTypeEnum.WMS_INVOICE_SHEET, newBase.getInvoiceId(),
                newBase.getBillCode(), newBase.getSourceOrderId());

        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(newBase.getInvoiceId(), newBase.getBillCode(), remarks);

        if (Objects.nonNull(plan)) {
            updateInvoicePlan(newBase, plan);
        } else {
            // 获取默认的运输方案信息
            wmsInvoiceService.updateOrderTransPlan(base.getInvoiceId(), newBase);
        }
    }

    /**
     * 剩余需要发货的标品数量 = 变更后的标品数量 - 已发货的标品数量
     *
     * @param detail           变更的产品信息
     * @param shippedNormalMap 已发货的标品数量
     * @return 剩余的标品数量(不小于0)
     */
    private BigDecimal remainingNormalQuantity(BizChangeOrderProductReqVo detail, Map<String, BigDecimal> shippedNormalMap) {
        return AmountUtil.subtract(detail.getNormalQuantity(), shippedNormalMap.getOrDefault(detail.getSkuStockUpKey(), BigDecimal.ZERO)).max(BigDecimal.ZERO);
    }

    /**
     * 剩余需要发货的赠品数量 = 变更后的赠品数量 - 已发货的赠品数量
     *
     * @param detail             变更的产品信息
     * @param shippedGiveawayMap 已发货的赠品数量
     * @return 剩余的赠品数量(不小于0)
     */
    private BigDecimal remainingGiveawayQuantity(BizChangeOrderProductReqVo detail, Map<String, BigDecimal> shippedGiveawayMap) {
        return AmountUtil.subtract(detail.getGiveawayQuantity(), shippedGiveawayMap.getOrDefault(detail.getSkuStockUpKey(), BigDecimal.ZERO)).max(BigDecimal.ZERO);
    }


    /**
     * 新生成的出运计划单,运输方案调整
     *
     * @param bizSaleChangeReqVo 变更信息
     * @param plan               运输方案
     */
    private void updatePlan(BizSaleChangeReqVo bizSaleChangeReqVo, BizOrderTransPlanCard plan) {
        if (Objects.isNull(plan)) {
            return;
        }
        // 运输方案只挂回本销售订单自己的出运单：按 sale_id 取数会把源单为售后补发单的单带进来，
        // 它们排在前面时本次变更的运输方案会被写到别人的单上
        List<WmsInvoiceBase> wmsInvoiceBaseList = getValidInvoiceList(
                Collections.singletonList(bizSaleChangeReqVo.getSaleOrderId()), bizSaleChangeReqVo.getSaleOrderType())
                .stream()
                .filter(invoice -> Objects.equals(invoice.getSourceOrderId(), bizSaleChangeReqVo.getSaleOrderId()))
                .toList();
        if (CollUtil.isEmpty(wmsInvoiceBaseList)) {
            return;
        }

        WmsInvoiceBase wmsInvoiceBase = wmsInvoiceBaseList.get(0);
        updateInvoicePlan(wmsInvoiceBase, plan);
    }

    /**
     * 更新出运计划单的运输方案信息
     *
     * @param newBase 要更新的出运计划单
     * @param plan    出运计划单信息
     */
    private void updateInvoicePlan(WmsInvoiceBase newBase, BizOrderTransPlanCard plan) {
        if (ObjectUtil.hasNull(newBase, plan)) {
            return;
        }
        // 更新运输方案
        plan.setCardId(null);
        plan.setBillId(newBase.getInvoiceId());
        plan.setBillCode(newBase.getBillCode());
        for (BizOrderTransPlan transPlan : plan.getTransPlans()) {
            transPlan.setId(null);
            transPlan.setCardId(null);
        }
        bizOrderTransPlanService.transPlanManage(plan);
    }

    /**
     * 组装需要发送的变更消息
     *
     * @param list  变更的数据
     * @param param 变更信息
     * @return 发送的消息信息
     */
    private List<MessagePushParamVo> handlerChangePushMsg(List<WmsInvoiceBase> list, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(list)) {
            return Lists.newArrayList();
        }
        Map<Long, List<WmsInvoiceBase>> applicationCancelMap =
                list.stream().collect(Collectors.groupingBy(WmsInvoiceBase::getCreateBy));
        return MessageChangeUtil.getMessageChangePush(param, applicationCancelMap, WmsInvoiceBase::getInvoiceId,
                WmsInvoiceBase::getBillCode, WmsInvoiceBase::getCreateBy, BizSourceBillTypeEnum.WMS_INVOICE_SHEET);
    }

    /**
     * 组装需要发送的删除消息
     *
     * @param list  变更的数据
     * @param param 变更信息
     * @return 发送的消息信息
     */
    private List<MessagePushParamVo> handlerDelPushMsg(List<WmsInvoiceBase> list, BizOrderChangeParamVo param) {
        if (CollUtil.isEmpty(list)) {
            return com.google.common.collect.Lists.newArrayList();
        }
        Map<Long, List<WmsInvoiceBase>> applicationCancelMap =
                list.stream().collect(Collectors.groupingBy(WmsInvoiceBase::getCreateBy));
        return MessageChangeUtil.getMessageDelPush(param, applicationCancelMap, WmsInvoiceBase::getBillCode, BizSourceBillTypeEnum.WMS_INVOICE_SHEET);
    }

    /**
     * 获取有效单据列表
     *
     * @param sourceOrderIdList 源单id集合
     * @param sourceOrderType   源单类型
     * @return 有效单据列表
     */
    private List<WmsInvoiceBase> getValidInvoiceList(List<Long> sourceOrderIdList, Integer sourceOrderType) {
        if (CollUtil.isEmpty(sourceOrderIdList) || sourceOrderType == null) {
            return Lists.newArrayList();
        }
        List<WmsInvoiceBase> invoiceBases = wmsInvoiceQueryService.queryInvoiceList(sourceOrderIdList, sourceOrderType);
        return invoiceBases.stream().filter(e -> !Objects.equals(e.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue())).toList();
    }

}
