package com.huake.erp.pm.service.cancel;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.wms.OutsourcingInventoryReverseService;
import com.huake.erp.wms.service.cancel.WmsSettlementCancelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 委外入库单订单逆向服务类
 *
 * @author heyangyang
 * @since 2025-08-23
 */
@Slf4j
@Service
public class PmOutsourcingOutboundCancelService extends ServiceImpl<PmOutsourcingOutboundMapper, PmOutsourcingOutbound> {

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private OutsourcingInventoryReverseService outsourcingInventoryReverseService;
    @Resource
    private WmsSettlementCancelService settlementCancelService;

    /**
     * 获取委外出库单的制单人信息
     *
     * @param sourceOrderIds   源单id
     * @param excludeCompleted 是否排除已完成
     * @return 出库单的制单人信息
     */
    public Collection<BizOrderCreatorVO> getOrderCreatorList(Set<Long> sourceOrderIds, Boolean excludeCompleted) {
        log.info("PmOutsourcingOutboundCancelService::getOrderCreatorList: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return CollUtil.newArrayList();
        }

        LambdaQueryWrapper<PmOutsourcingOutbound> wrapper = new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .ne(PmOutsourcingOutbound::getPreparedBy, CommonConstants.SYSTEM_BY)
                .in(PmOutsourcingOutbound::getSourceOrderId, sourceOrderIds);
        if (excludeCompleted) {
            wrapper.ne(PmOutsourcingOutbound::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        List<PmOutsourcingOutbound> outboundList = list(wrapper);
        if (CollUtil.isEmpty(outboundList)) {
            return CollUtil.newArrayList();
        }

        List<BizOrderCreatorVO> creatorVos = getBizOrderCreatorVOS(outboundList);

        Set<Long> outboundIdList = outboundList.stream().map(PmOutsourcingOutbound::getOutboundId).collect(Collectors.toSet());

        if (excludeCompleted) {
            creatorVos.addAll(settlementCancelService.getOrderCreatorByClose(outboundIdList));
        } else {
            creatorVos.addAll(settlementCancelService.getOrderCreatorList(outboundIdList));
        }

        return creatorVos;
    }

    /**
     * 委外出库单冻结
     *
     * @param sourceOrderIds 源单id集合
     */
    public void freezeOrder(List<Long> sourceOrderIds) {
        log.info("PmOutsourcingOutboundCancelService::updateEntryFreeze: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingOutbound> outboundList = list(new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .in(PmOutsourcingOutbound::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(outboundList)) {
            return;
        }

        List<Long> outboundIdList = outboundList.stream().map(PmOutsourcingOutbound::getOutboundId).toList();

        //入库单冻结
        update(new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getOrderFreezeStatus, Boolean.TRUE)
                .in(PmOutsourcingOutbound::getOutboundId, outboundIdList));

        // 冻结下游单据
        log.error("委外出库单冻结->下游单据 orderIds = {}", outboundIdList);
        settlementCancelService.freezeOrderWithBackward(Sets.newHashSet(outboundIdList));
    }

    /**
     * 委外出库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(List<Long> sourceOrderIds) {
        log.info("PmOutsourcingOutboundCancelService::unFreezeOrderWithBackward: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<PmOutsourcingOutbound> outboundList = list(new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .in(PmOutsourcingOutbound::getSourceOrderId, sourceOrderIds));
        if (CollUtil.isEmpty(outboundList)) {
            return;
        }

        List<Long> outboundIdList = outboundList.stream().map(PmOutsourcingOutbound::getOutboundId).toList();

        //入库单解除冻结
        update(new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getOrderFreezeStatus, Boolean.FALSE)
                .in(PmOutsourcingOutbound::getOutboundId, outboundIdList));

        log.error("委外出库单解冻->下游单据 orderIds = {}", outboundIdList);
        settlementCancelService.unFreezeOrderWithBackward(Sets.newHashSet(outboundIdList));
    }

    /**
     * 委外出库单 作废/关闭
     *
     * @param sourceOrderIds  采购、生产订单ids
     * @param operateTypeEnum 操作类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void doCancelOrder(List<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        log.info("PmOutsourcingOutboundCancelService::updateEntryCancel: {}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        LambdaQueryWrapper<PmOutsourcingOutbound> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOutbound>()
                .in(PmOutsourcingOutbound::getSourceOrderId, sourceOrderIds);

        List<PmOutsourcingOutbound> outboundList = list(queryWrapper);
        List<Long> allOutboundIdList = outboundList.stream().map(PmOutsourcingOutbound::getOutboundId).toList();


        // 下游物流结算单据
        log.error("源单据关闭后的委外出库出库业务处理->下游单据 物流结算单 outBoundBillIds = {}", allOutboundIdList);
        settlementCancelService.cancelOrder(allOutboundIdList.stream().collect(Collectors.toSet()), operateTypeEnum, operateName);


        // 关闭过滤已完成的单据
        if (operateTypeEnum.isClose()) {
            queryWrapper.ne(PmOutsourcingOutbound::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
            outboundList = outboundList.stream()
                    .filter(item -> !Objects.equals(item.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                    .toList();
        }

        if (CollUtil.isEmpty(outboundList)) {
            return;
        }

        for (PmOutsourcingOutbound outbound : outboundList) {
            PmOutsourcingOrder order = pmOutsourcingOrderService.getById(outbound.getOrderId());
            if (order != null) {
                // 作废事务内登记冲销出库 Saga（动作 10 -> 逆向成本结转），提交后再派发 WMS
                outsourcingInventoryReverseService.registerReverseOutbound(order, outbound);
            }
        }

        // 待审核的 取消审核
        List<Long> pendingIds = outboundList.stream()
                .filter(item -> Objects.equals(item.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(PmOutsourcingOutbound::getOutboundId).toList();
        if (CollUtil.isNotEmpty(pendingIds)) {
            processOperation.batchCancel(pendingIds);
            update(new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                    .set(PmOutsourcingOutbound::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(PmOutsourcingOutbound::getOutboundId, pendingIds));
        }
        // 委外出库单作废
        List<Long> outboundIds = outboundList.stream().map(PmOutsourcingOutbound::getOutboundId).toList();
        update(new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(PmOutsourcingOutbound::getOutboundId, outboundIds));
    }

    /**
     * 获取订单创建者列表
     *
     * @param outboundList 委外出库单
     * @return 订单创建者列表
     */
    private static List<BizOrderCreatorVO> getBizOrderCreatorVOS(List<PmOutsourcingOutbound> outboundList) {
        List<BizOrderCreatorVO> creatorVos = Lists.newArrayList();
        for (PmOutsourcingOutbound pmOutsourcingOutbound : outboundList) {
            BizOrderCreatorVO bizOrderCreatorVo = new BizOrderCreatorVO();
            bizOrderCreatorVo.setOrderId(pmOutsourcingOutbound.getOutboundId());
            bizOrderCreatorVo.setOrderType(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
            bizOrderCreatorVo.setOrderCode(pmOutsourcingOutbound.getBillCode());
            bizOrderCreatorVo.setCreateBy(pmOutsourcingOutbound.getPreparedBy());
            bizOrderCreatorVo.setCreateName(pmOutsourcingOutbound.getPreparedName());
            creatorVos.add(bizOrderCreatorVo);
        }
        return creatorVos;
    }
}
