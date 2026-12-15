package com.huake.erp.wms.service.cancel;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 出库单作废服务实现类
 *
 * @author xiaokang
 * @since 2024-11-13
 */
@Service
@Slf4j
public class WmsOutboundDeliveryCancelService extends ServiceImpl<WmsOutboundDeliveryBaseMapper, WmsOutboundDeliveryBase> {

    @Resource
    private WmsOutboundDeliveryBaseService outboundDeliveryBaseService;
    @Resource
    private WmsSettlementCancelService settlementCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsDeclarationDocumentsCancelService wmsDeclarationDocumentsCancelService;

    /**
     * 订单作废-根据销售订单获出库单制单人数据集合
     *
     * @param sourceOrderIds 销售订单ID集合
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getOrderCreatorList(Set<Long> sourceOrderIds) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return new ArrayList<>();
        }
        log.info("出库单作废获取制单人 sourceOrderIds = {}", sourceOrderIds);
        List<BizOrderCreatorVO> result = Lists.newArrayList();
        LambdaQueryWrapper<WmsOutboundDeliveryBase> queryWrapper = new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .in(WmsOutboundDeliveryBase::getSourceBillId, sourceOrderIds)
                .ne(WmsOutboundDeliveryBase::getPreparedBy, CommonConstants.SYSTEM_BY)
                .eq(WmsOutboundDeliveryBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<WmsOutboundDeliveryBase> outboundDeliveryBases = list(queryWrapper);

        for (WmsOutboundDeliveryBase outboundDeliveryBase : outboundDeliveryBases) {
            BizOrderCreatorVO vo = new BizOrderCreatorVO();
            vo.setOrderId(outboundDeliveryBase.getBillId());
            vo.setOrderType(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
            vo.setOrderCode(outboundDeliveryBase.getBillCode());
            vo.setCreateBy(outboundDeliveryBase.getPreparedBy());
            vo.setCreateName(outboundDeliveryBase.getPreparedName());
            result.add(vo);
        }
        Set<Long> ids = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).collect(Collectors.toSet());
        result.addAll(settlementCancelService.getOrderCreatorList(ids));
        return result;
    }


    /**
     * 出库单冻结+下游
     *
     * @param orderIdList 拣配包装单单ID
     */
    public void freezeOrderWithBackward(List<Long> orderIdList, Integer sourceBillType) {
        log.info("出库单冻结 orderIdList = {} sourceBillType = {}", orderIdList, sourceBillType);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        List<WmsOutboundDeliveryBase> outboundDeliveryBases = getOutboundListBySourceBillIds(orderIdList, sourceBillType);
        List<Long> outBoundBillIds = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
        if (CollUtil.isEmpty(outBoundBillIds)) {
            log.info("出库单冻结->未找到对应出库单");
            return;
        }
        LambdaUpdateWrapper<WmsOutboundDeliveryBase> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                .set(WmsOutboundDeliveryBase::getOrderFreezeStatus, true)
                .in(WmsOutboundDeliveryBase::getBillId, outBoundBillIds);
        super.update(orderUpdateWrapper);

        // 冻结下游单据
        log.error("出库单冻结->下游单据 orderIds = {}", outBoundBillIds);
        settlementCancelService.freezeOrderWithBackward(Sets.newHashSet(outBoundBillIds));
    }


    /**
     * 出库单解冻
     *
     * @param orderIdList 销售订单ID
     */
    public void unFreezeOrderWithBackward(List<Long> orderIdList, Integer sourceBillType) {
        log.info("出库单解冻 orderIdList = {} sourceBillType = {}", orderIdList, sourceBillType);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }
        List<WmsOutboundDeliveryBase> outboundDeliveryBases = getOutboundListBySourceBillIds(orderIdList, sourceBillType);
        List<Long> outBoundBillIds = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
        if (CollUtil.isEmpty(outBoundBillIds)) {
            log.info("出库单解冻->未找到对应出库单");
            return;
        }
        LambdaUpdateWrapper<WmsOutboundDeliveryBase> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                .set(WmsOutboundDeliveryBase::getOrderFreezeStatus, false)
                .in(WmsOutboundDeliveryBase::getBillId, outBoundBillIds);
        super.update(orderUpdateWrapper);

        // 解冻下游单据
        log.error("出库单解冻->下游单据 orderIdList = {}", outBoundBillIds);
        settlementCancelService.unFreezeOrderWithBackward(Sets.newHashSet(outBoundBillIds));
    }


    /**
     * 出库单作废
     *
     * @param orderIdList     销售订单ID
     * @param sourceBillType  源单类型
     * @param operateTypeEnum 操作类型
     */
    public void cancelOrder(List<Long> orderIdList, Integer sourceBillType, BizOrderOperateTypeEnum operateTypeEnum, String operateName) {
        log.info("出库单作废 orderIdList = {} sourceBillType = {} operateTypeEnum = {}", orderIdList, sourceBillType, operateTypeEnum);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }

        List<WmsOutboundDeliveryBase> outboundDeliveryBases = getOutboundListBySourceBillIds(orderIdList, sourceBillType);
        if (CollUtil.isEmpty(outboundDeliveryBases)) {
            log.info("出库单作废->未找到对应出库单");
            return;
        }
        // 待审核的取消审核
        List<Long> pendingIdList = outboundDeliveryBases.stream()
                .filter(item -> Objects.equals(item.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsOutboundDeliveryBase::getBillId).toList();
        if (CollUtil.isNotEmpty(pendingIdList)) {
            processOperation.batchCancel(pendingIdList);
            update(new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                    .set(WmsOutboundDeliveryBase::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsOutboundDeliveryBase::getBillId, pendingIdList)
            );
        }
        List<Long> outBoundBillIds = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).toList();

        LambdaUpdateWrapper<WmsOutboundDeliveryBase> updateWrapper = new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                .set(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .in(WmsOutboundDeliveryBase::getBillId, outBoundBillIds);
        Boolean isClose = operateTypeEnum.isClose();
        if (isClose) {
            // 如果是关闭 排除已完成
            updateWrapper.ne(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue());
        }
        super.update(updateWrapper);

        // 作废下游单据
        log.error("出库单作废->下游单据 orderIdList = {} operateTypeEnum = {}", outBoundBillIds, operateTypeEnum);
        settlementCancelService.cancelOrder(Sets.newHashSet(outBoundBillIds), operateTypeEnum, operateName);
    }


    private List<WmsOutboundDeliveryBase> getOutboundListBySourceBillIds(List<Long> sourceBillIds, Integer sourceBillType) {
        LambdaQueryWrapper<WmsOutboundDeliveryBase> queryWrapper = new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .eq(WmsOutboundDeliveryBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(WmsOutboundDeliveryBase::getSourceBillType, sourceBillType)
                .in(WmsOutboundDeliveryBase::getSourceBillId, sourceBillIds);
        return list(queryWrapper);
    }

    /**
     * 订单关闭-根据销售订单获出库单制单人数据集合
     *
     * @param orderId 销售订单ID
     * @return 制单人数据集合
     */
    public List<BizOrderCreatorVO> getCloseSourceOrderCreatorList(Long orderId) {
        log.info("出库单关闭废获取制单人 orderId = {}", orderId);
        List<BizOrderCreatorVO> result = Lists.newArrayList();
        LambdaQueryWrapper<WmsOutboundDeliveryBase> queryWrapper = new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .eq(WmsOutboundDeliveryBase::getOrderId, orderId)
                .ne(WmsOutboundDeliveryBase::getPreparedBy, CommonConstants.SYSTEM_BY)
                .eq(WmsOutboundDeliveryBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<WmsOutboundDeliveryBase> outboundDeliveryBases = list(queryWrapper);
        if (CollUtil.isEmpty(outboundDeliveryBases)) {
            return result;
        }

        for (WmsOutboundDeliveryBase outboundDeliveryBase : outboundDeliveryBases) {
            // 关闭 需要过滤掉已完成出运计划单
            if (BizOrderStatusEnum.COMPLETED.getValue().equals(outboundDeliveryBase.getBillStatus())) {
                continue;
            }
            BizOrderCreatorVO vo = new BizOrderCreatorVO();
            vo.setOrderId(outboundDeliveryBase.getBillId());
            vo.setOrderType(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue());
            vo.setOrderCode(outboundDeliveryBase.getBillCode());
            vo.setCreateBy(outboundDeliveryBase.getPreparedBy());
            vo.setCreateName(outboundDeliveryBase.getPreparedName());
            result.add(vo);
        }
        // 获取下游物流结算单单据制单人
        Set<Long> ids = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).collect(Collectors.toSet());
        result.addAll(settlementCancelService.getOrderCreatorByClose(ids));
        return result;
    }

    /**
     * 源单据关闭后的出库业务处理
     *
     * @param orderIdList 销售订单ID
     */
    public void sourceCloseOrderCancel(List<Long> orderIdList, Integer sourceBillType, String operateName) {
        log.info("源单据关闭后的出库业务处理 orderIdList = {} sourceBillType = {}", orderIdList, sourceBillType);
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }

        List<WmsOutboundDeliveryBase> outboundDeliveryBases = getOutboundListBySourceBillIds(orderIdList, sourceBillType);
        if (CollUtil.isEmpty(outboundDeliveryBases)) {
            log.info("源单据关闭后的出库业务处理->未找到对应出库单");
            return;
        }
        // 待审核的取消审核
        List<Long> pendingIdList = outboundDeliveryBases.stream()
                .filter(item -> Objects.equals(item.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsOutboundDeliveryBase::getBillId).toList();
        if (CollUtil.isNotEmpty(pendingIdList)) {
            processOperation.batchCancel(pendingIdList);
            update(new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                    .set(WmsOutboundDeliveryBase::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .in(WmsOutboundDeliveryBase::getBillId, pendingIdList)
            );
        }
        Set<Long> outBoundBillIds = outboundDeliveryBases.stream().map(WmsOutboundDeliveryBase::getBillId).collect(Collectors.toSet());
        LambdaUpdateWrapper<WmsOutboundDeliveryBase> orderUpdateWrapper = new LambdaUpdateWrapper<WmsOutboundDeliveryBase>()
                .set(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .ne(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .in(WmsOutboundDeliveryBase::getBillId, outBoundBillIds);
        super.update(orderUpdateWrapper);

        // 下游物流结算单据
        log.error("源单据关闭后的出库业务处理->下游单据 物流结算单 outBoundBillIds = {}", outBoundBillIds);
        settlementCancelService.cancelOrder(outBoundBillIds, BizOrderOperateTypeEnum.CLOSED, operateName);
    }

    public void checkOrderCancel(Set<Long> sourceOrderIds, BizOrderOperateTypeEnum operateTypeEnum) throws ServiceException {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsOutboundDeliveryBase> entryBases = list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .in(WmsOutboundDeliveryBase::getSourceBillId, sourceOrderIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        Set<Long> entryIds = entryBases.stream().map(WmsOutboundDeliveryBase::getBillId).collect(Collectors.toSet());
        settlementCancelService.checkOrderCancel(entryIds, BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), operateTypeEnum);
    }

    /**
     * 根据上游单据校验下游出库单是否存在已完成的数据
     *
     * @param sourceOrderIds 源订单ID集合
     * @return true 存在已完成的出库单 false 不存在已完成的出库单
     */
    public boolean checkRevoke(List<Long> sourceOrderIds) {
        long count = count(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .in(WmsOutboundDeliveryBase::getSourceBillId, sourceOrderIds)
                .eq(WmsOutboundDeliveryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
        );
        return count > NumberConstants.LONG_ZERO;
    }

    public List<WmsOutboundDeliveryBase> getOutBoundDeliveryByPackingId(Long sourceOrderId, Integer sourceOrderType) {
        return list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .eq(WmsOutboundDeliveryBase::getSourceBillId, sourceOrderId)
                .eq(WmsOutboundDeliveryBase::getSourceBillType, sourceOrderType));
    }

    public void deleteOutboundDeliveryBySourceInfo(Long sourceOrderId, Integer sourceOrderType) {
        List<WmsOutboundDeliveryBase> outBoundDeliveryList = getOutBoundDeliveryByPackingId(sourceOrderId, sourceOrderType);
        if (CollUtil.isNotEmpty(outBoundDeliveryList)) {
            List<Long> outboundIds = outBoundDeliveryList.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
            outboundDeliveryBaseService.doDelete(outboundIds);
        }
    }

    /**
     * 出运计划撤回完成时清理其自动生成的直发销售出库单。
     *
     * <p>直发出库单（来源=出运计划单）由审批后的直发出库 Saga 自动驱动，不经过拣配链生成，
     * 撤回清理拣配单时不会被带走。撤回前置校验已拦截已完成出库单、门禁已拦截活动 Saga，
     * 此处仅物理删除未出库的孤儿直发单，与拣配单撤回清理下游出库单同构。</p>
     *
     * @param invoiceIds 出运计划单ID集合
     */
    public void deleteDirectOutboundByInvoiceIds(List<Long> invoiceIds) {
        if (CollUtil.isEmpty(invoiceIds)) {
            return;
        }
        List<WmsOutboundDeliveryBase> directOutbounds = list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .in(WmsOutboundDeliveryBase::getSourceBillId, invoiceIds)
                .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()));
        if (CollUtil.isEmpty(directOutbounds)) {
            return;
        }
        List<Long> deletableIds = directOutbounds.stream()
                .filter(item -> BizOrderStatusEnum.UN_COMPLETED.getValue().equals(item.getBillStatus()))
                .map(WmsOutboundDeliveryBase::getBillId).toList();
        directOutbounds.stream()
                .filter(item -> !BizOrderStatusEnum.UN_COMPLETED.getValue().equals(item.getBillStatus()))
                .forEach(item -> log.warn("出运计划撤回跳过非未出库状态的直发出库单，billId = {}，billStatus = {}",
                        item.getBillId(), item.getBillStatus()));
        if (CollUtil.isNotEmpty(deletableIds)) {
            outboundDeliveryBaseService.doDelete(deletableIds);
        }
        log.info("出运计划撤回清理直发出库单，invoiceIds = {}，deleted = {}，skipped = {}",
                invoiceIds, deletableIds.size(), directOutbounds.size() - deletableIds.size());
    }
}
