package com.huake.erp.pm.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.wms.OutsourcingInventoryReverseService;
import com.huake.erp.wms.service.cancel.WmsOutQualityInspectionCancelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2025-08-25
 */
@Service
@Slf4j
public class PmOutsourcingPackingCancelService extends ServiceImpl<PmOutsourcingPackingBaseMapper, PmOutsourcingPackingBase> {


    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsOutQualityInspectionCancelService wmsOutQualityInspectionCancelService;
    @Resource
    private PmOutsourcingOutboundCancelService pmOutsourcingOutboundCancelService;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private OutsourcingInventoryReverseService outsourcingInventoryReverseService;

    /**
     * 根据委外发料单id集合获取委外拣配单创建人
     *
     * @param issueIdSet
     * @param excludeCompleted
     * @return
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> issueIdSet, boolean excludeCompleted) {

        if (CollUtil.isEmpty(issueIdSet)) {
            return CollUtil.newArrayList();
        }
        LambdaQueryWrapper<PmOutsourcingPackingBase> wrapper = new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIdSet)
                .ne(PmOutsourcingPackingBase::getPreparedBy, CommonConstants.SYSTEM_BY);

        List<PmOutsourcingPackingBase> packingBases = list(wrapper);
        if (CollUtil.isEmpty(packingBases)) {
            return CollUtil.newArrayList();
        }

        Set<Long> packingOrderIds = packingBases.stream().map(PmOutsourcingPackingBase::getOrderId).collect(Collectors.toSet());
        if (excludeCompleted) {
            packingBases = packingBases.stream()
                    .filter(packingBase -> !Objects.equals(packingBase.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                    .collect(Collectors.toList());
        }

        List<BizOrderCreatorVO> orderCreatorVos = packingBases.stream().map(e -> {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(e.getOrderId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue());
            bizOrderCreatorVo.setOrderCode(e.getBillCode());
            bizOrderCreatorVo.setCreateBy(e.getPreparedBy());
            bizOrderCreatorVo.setCreateName(e.getPreparedName());
            return bizOrderCreatorVo;
        }).collect(Collectors.toList());

        //  委外出库单
        orderCreatorVos.addAll(pmOutsourcingOutboundCancelService.getOrderCreatorList(packingOrderIds, excludeCompleted));

        return orderCreatorVos;
    }

    /**
     * 冻结委外拣配单
     *
     * @param issueIds 委外发料单id集合
     */
    public void freezeOrderWithBackward(List<Long> issueIds) {
        log.info("PmOutsourcingPackingCancelService::freezeOrderWithIssueIds: {}", issueIds);
        if (CollUtil.isEmpty(issueIds)) {
            return;
        }
        List<PmOutsourcingPackingBase> packingBases = list(new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));
        if (CollUtil.isEmpty(packingBases)) {
            return;
        }
        // 单据冻结
        update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));

        List<Long> packingIdList = packingBases.stream().map(packingBase -> packingBase.getOrderId()).collect(Collectors.toList());

        // 委外出库单冻结
        pmOutsourcingOutboundCancelService.freezeOrder(packingIdList);

        // 出库检验单冻结
        wmsOutQualityInspectionCancelService.freezeOrder(packingIdList);
    }

    /**
     * 解冻委外拣配单
     *
     * @param issueIds 委外发料单id集合
     */
    public void unFreezeOrderWithIssueIds(List<Long> issueIds) {
        log.info("PmOutsourcingPackingCancelService::unFreezeOrderWithIssueIds: {}", issueIds);
        if (CollUtil.isEmpty(issueIds)) {
            return;
        }
        List<PmOutsourcingPackingBase> packingBases = list(new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));
        if (CollUtil.isEmpty(packingBases)) {
            return;
        }
        //委外拣配单单解除冻结
        update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));

        // 委外出库单解冻
        pmOutsourcingOutboundCancelService.unFreezeOrder(packingBases.stream().map(PmOutsourcingPackingBase::getOrderId).collect(Collectors.toList()));

        // 出库检验单解冻
        wmsOutQualityInspectionCancelService.unFreezeOrder(packingBases.stream().map(PmOutsourcingPackingBase::getOrderId).collect(Collectors.toList()));
    }

    /**
     * 根据原单关闭委外拣配单
     *
     * @param issueIds 委外发料单id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void sourceCloseOrderCancel(List<Long> issueIds, String operateName) {
        log.info("PmOutsourcingPackingCancelService::sourceCloseOrderCancel: {}", issueIds);
        if (CollUtil.isEmpty(issueIds)) {
            return;
        }
        List<PmOutsourcingPackingBase> packingBases = list(new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));

        List<PmOutsourcingPackingBase> canceledPackingBases = packingBases.stream()
                .filter(item -> !Objects.equals(item.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .toList();
        List<Long> packingIdList = canceledPackingBases.stream()
                .map(PmOutsourcingPackingBase::getOrderId).toList();

        // 委外出库单作废
        pmOutsourcingOutboundCancelService.doCancelOrder(packingIdList, BizOrderOperateTypeEnum.CLOSED, operateName);

        // 出库检验单作废
        wmsOutQualityInspectionCancelService.doCancelOrder(packingIdList, BizOrderOperateTypeEnum.CLOSED);

        cancelPick(canceledPackingBases);

        // 过滤已完成的
        packingBases = canceledPackingBases;

        if (CollUtil.isEmpty(packingBases)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = packingBases.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingPackingBase::getOrderId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                    .set(PmOutsourcingPackingBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmOutsourcingPackingBase::getOrderId, pendingIds));
        }
        // 委外发料单作废
        update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));

    }

    /**
     * 根据原单作废委外拣配单
     *
     * @param issueIds
     * @param operateName 作废操作名称
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(List<Long> issueIds, String operateName) {
        cancelOrders(issueIds, operateName, false);
    }

    /**
     * 出库逆向完成后作废拣配并按恢复量登记撤拣，不再次登记已成功的出库冲回。
     *
     * @param issueIds    发料单 ID
     * @param operateName 操作名称
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelAfterOutbound(List<Long> issueIds, String operateName) {
        cancelOrders(issueIds, operateName, true);
    }

    private void cancelOrders(List<Long> issueIds, String operateName, boolean outboundReversed) {
        log.info("PmOutsourcingPackingCancelService::doCancelOrder: {}", issueIds);
        if (CollUtil.isEmpty(issueIds)) {
            return;
        }
        List<PmOutsourcingPackingBase> entryBases = list(new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        // 待审核的 取消审核
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingPackingBase::getOrderId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                    .set(PmOutsourcingPackingBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmOutsourcingPackingBase::getOrderId, pendingIds));
        }
        List<Long> packingIdList = entryBases.stream().map(PmOutsourcingPackingBase::getOrderId).collect(Collectors.toList());

        // 委外拣配单作废
        if (!outboundReversed) {
            pmOutsourcingOutboundCancelService.doCancelOrder(packingIdList, BizOrderOperateTypeEnum.CANCEL, operateName);
        }

        // 出库检验单作废
        wmsOutQualityInspectionCancelService.doCancelOrder(packingIdList, BizOrderOperateTypeEnum.CANCEL);

        cancelPick(entryBases);

        update(new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                .set(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(PmOutsourcingPackingBase::getSourceOrderId, issueIds));

    }

    private void cancelPick(List<PmOutsourcingPackingBase> packingBases) {
        // 已确认口径与出运链 agree() 对齐：无审批流拣配单完成后 flowState=EMPTY，同样登记撤销拣货
        for (PmOutsourcingPackingBase packing : packingBases.stream()
                .filter(item -> Boolean.TRUE.equals(PcsFlowStateEnum.agree(item.getFlowStatus()))).toList()) {
            PmOutsourcingOrder order = pmOutsourcingOrderService.getById(packing.getOutsourceOrderId());
            if (order != null) {
                // 作废事务内登记撤销拣货 Saga（动作 8），提交后再派发 WMS
                outsourcingInventoryReverseService.registerCancelPackingPick(order, packing);
            }
        }
    }
}
