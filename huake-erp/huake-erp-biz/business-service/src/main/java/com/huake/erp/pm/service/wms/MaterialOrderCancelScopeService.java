package com.huake.erp.pm.service.wms;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.dao.PmOutsourcingIssueMapper;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.dao.PmProductionEntryMapper;
import com.huake.erp.pm.dao.PmProductionRequisitionMapper;
import com.huake.erp.pm.dao.PmProductionReturnEntryMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 冻结生产、委外作废链的下游单据范围，避免恢复时等待到其他订单或新建单据。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Slf4j
@Service
public class MaterialOrderCancelScopeService {

    @Resource
    private PmProductionReturnEntryMapper returnMapper;
    @Resource
    private PmProductionEntryMapper productionEntryMapper;
    @Resource
    private PmProductionRequisitionMapper requisitionMapper;
    @Resource
    private WmsEntryBaseMapper entryMapper;
    @Resource
    private PmOutsourcingEntryMapper outsourcingEntryMapper;
    @Resource
    private PmOutsourcingIssueMapper issueMapper;
    @Resource
    private PmOutsourcingPackingBaseMapper packingMapper;
    @Resource
    private PmOutsourcingOutboundMapper outboundMapper;

    /**
     * 在原作废事务中按实际单据关系保存不可变范围。
     *
     * @param orderId   生产或委外订单 ID
     * @param orderType 业务单据类型
     * @return 按类型分组的单据身份
     */
    public Map<Integer, List<Long>> snapshot(Long orderId, Integer orderType) {
        log.debug("开始读取物料作废单据范围，orderId={}，orderType={}", orderId, orderType);
        // 1. 订单自身及其退料属于两条线路共有的身份范围。
        Map<Integer, List<Long>> bills = new LinkedHashMap<>();
        bills.put(orderType, List.of(orderId));
        bills.put(BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue(), returnMapper.selectList(
                        new LambdaQueryWrapper<PmProductionReturnEntry>().eq(PmProductionReturnEntry::getSourceBillId, orderId))
                .stream().map(PmProductionReturnEntry::getEntryId).sorted().toList());
        // 2. 生产按领料关联，委外按发料、拣配和出库关联，分别批量加载。
        if (BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(orderType)) {
            bills.put(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), productionEntryMapper.selectList(
                            new LambdaQueryWrapper<PmProductionEntry>().eq(PmProductionEntry::getSourceBillId, orderId))
                    .stream().map(PmProductionEntry::getEntryId).sorted().toList());
            bills.put(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), entryMapper.selectList(
                            new LambdaQueryWrapper<WmsEntryBase>().eq(WmsEntryBase::getSourceBillId, orderId))
                    .stream().map(WmsEntryBase::getEntryId).sorted().toList());
            bills.put(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(), requisitionMapper.selectList(
                            new LambdaQueryWrapper<PmProductionRequisition>().eq(PmProductionRequisition::getSourceOrderId, orderId))
                    .stream().map(PmProductionRequisition::getRequisitionId).sorted().toList());
        } else {
            addOutsourcing(bills, orderId);
        }
        log.debug("读取物料作废单据范围完成，orderId={}，orderType={}", orderId, orderType);
        return bills;
    }

    /**
     * 委外按订单、发料、拣配、出库逐层批量读取，不按全库活动任务猜测依赖。
     */
    private void addOutsourcing(Map<Integer, List<Long>> bills, Long orderId) {
        bills.put(BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), outsourcingEntryMapper.selectList(
                        new LambdaQueryWrapper<PmOutsourcingEntry>().eq(PmOutsourcingEntry::getSourceBillId, orderId))
                .stream().map(PmOutsourcingEntry::getEntryId).sorted().toList());
        List<Long> issues = issueMapper.selectList(new LambdaQueryWrapper<PmOutsourcingIssue>()
                        .eq(PmOutsourcingIssue::getSourceOrderId, orderId))
                .stream().map(PmOutsourcingIssue::getIssueId).sorted().toList();
        bills.put(BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue(), issues);
        List<Long> packings = issues.isEmpty() ? List.of() : packingMapper.selectList(
                        new LambdaQueryWrapper<PmOutsourcingPackingBase>().in(PmOutsourcingPackingBase::getSourceOrderId, issues))
                .stream().map(PmOutsourcingPackingBase::getOrderId).sorted().toList();
        bills.put(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue(), packings);
        bills.put(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue(), packings.isEmpty() ? List.of() : outboundMapper.selectList(
                        new LambdaQueryWrapper<PmOutsourcingOutbound>().in(PmOutsourcingOutbound::getSourceOrderId, packings))
                .stream().map(PmOutsourcingOutbound::getOutboundId).sorted().toList());
    }

    /**
     * 全链库存成功后清除已作废单据的过程冻结；不调用远程 Guard，不解冻仍有效单据。
     *
     * @param context 本次冻结的单据范围
     */
    public void clearCancelledFreezes(MaterialOrderCancelContext context) {
        log.info("清理物料作废过程冻结开始，orderId={}", context.getOrderId());
        // 1. 退料单只清除本订单已作废记录的过程冻结。
        Long orderId = context.getOrderId();
        returnMapper.update(null, new LambdaUpdateWrapper<PmProductionReturnEntry>()
                .eq(PmProductionReturnEntry::getSourceBillId, orderId)
                .eq(PmProductionReturnEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(PmProductionReturnEntry::getOrderFreezeStatus, false));
        // 2. 按生产与委外各自的真实下游关系批量收尾。
        if (BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(context.getOrderType())) {
            productionEntryMapper.update(null, new LambdaUpdateWrapper<PmProductionEntry>()
                    .eq(PmProductionEntry::getSourceBillId, orderId)
                    .eq(PmProductionEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .set(PmProductionEntry::getOrderFreezeStatus, false));
            entryMapper.update(null, new LambdaUpdateWrapper<WmsEntryBase>()
                    .eq(WmsEntryBase::getSourceBillId, orderId)
                    .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .set(WmsEntryBase::getOrderFreezeStatus, false));
            requisitionMapper.update(null, new LambdaUpdateWrapper<PmProductionRequisition>()
                    .eq(PmProductionRequisition::getSourceOrderId, orderId)
                    .eq(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .set(PmProductionRequisition::getOrderFreezeStatus, false));
        } else {
            clearOutsourcingFreezes(context);
        }
        log.info("清理物料作废过程冻结完成，orderId={}", context.getOrderId());
    }

    /**
     * 委外发料、拣配、出库分别按本次冻结身份批量收尾。
     */
    private void clearOutsourcingFreezes(MaterialOrderCancelContext context) {
        outsourcingEntryMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingEntry>()
                .eq(PmOutsourcingEntry::getSourceBillId, context.getOrderId())
                .eq(PmOutsourcingEntry::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(PmOutsourcingEntry::getOrderFreezeStatus, false));
        issueMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingIssue>()
                .eq(PmOutsourcingIssue::getSourceOrderId, context.getOrderId())
                .eq(PmOutsourcingIssue::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .set(PmOutsourcingIssue::getOrderFreezeStatus, false));
        List<Long> packingIds = context.getBills().getOrDefault(BizSourceBillTypeEnum.OUTSOURCING_PACKING.getValue(), List.of());
        if (!packingIds.isEmpty()) {
            packingMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingPackingBase>()
                    .in(PmOutsourcingPackingBase::getOrderId, packingIds)
                    .eq(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .set(PmOutsourcingPackingBase::getOrderFreezeStatus, false));
        }
        List<Long> outboundIds = context.getBills().getOrDefault(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue(), List.of());
        if (!outboundIds.isEmpty()) {
            outboundMapper.update(null, new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                    .in(PmOutsourcingOutbound::getOutboundId, outboundIds)
                    .eq(PmOutsourcingOutbound::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue())
                    .set(PmOutsourcingOutbound::getOrderFreezeStatus, false));
        }
    }
}
