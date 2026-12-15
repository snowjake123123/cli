package com.huake.erp.fms.service.filing.builder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.dao.WmsSettlementBaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsSettlementBase;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 类型 7 运单重建目标构建器。
 *
 * <p>关联链:票 → 电子报关单 → sales_order_rel → 出口订单 →
 * wms_outbound_delivery_base(orderId=订单ID,orderType=13 出口订单)【销售出库单】→
 * wms_settlement_base(sourceBillId=出库单ID,sourceBillType=9 出库单)【物流结算单】→
 * sys_file_related(objType=WMS_SETTLEMENT_ORDER(58),objId=结算单ID)。</p>
 *
 * <p>行:一结算单一行(relatedBillType=WMS_SETTLEMENT,relatedBillId=结算单ID,
 * relatedBillNo=结算单编号);文件:结算单附件(口径同类型 1:附件无业务分类标记,
 * 全部附件均视为运单附件)。</p>
 *
 * <p><b>口径(默认实现)</b>:一个出口订单可能对应多张出库单、一张出库单多张结算单,
 * 每结算单一行;"运单"取结算单附件,出库单本身不建行。</p>
 *
 * <p>来源撬动点(方案 B 下全部无需埋点,重建自动感知):</p>
 * <ul>
 *   <li>结算单附件上传/删除 → 文件对齐增删;</li>
 *   <li>结算单删除/换来源(sourceBillId 变更)→ 行集合变化;</li>
 *   <li>出库单换绑订单(若有)→ 行集合变化;</li>
 *   <li>电子报关单匹配/换绑(上游)→ 行集合整体变化。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Service
public class FilingWaybillTargetBuilder implements FilingMaterialTargetBuilder {

    /** 出库单订单类型:13 出口订单(BizSourceBillTypeEnum.EXPORT_ORDER) */
    private static final Integer OUTBOUND_ORDER_TYPE_EXPORT = 13;

    /** 结算单源单类型:9 出库单(WmsSettlementBase.sourceBillType 注释口径) */
    private static final Integer SETTLEMENT_SOURCE_TYPE_OUTBOUND = 9;

    @Resource
    private FilingSalesOrderChainResolver salesOrderChainResolver;
    @Resource
    private WmsOutboundDeliveryBaseMapper outboundDeliveryBaseMapper;
    @Resource
    private WmsSettlementBaseMapper settlementBaseMapper;
    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Override
    public FilingMaterialTypeEnum materialType() {
        return FilingMaterialTypeEnum.WAYBILL;
    }

    @Override
    public List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing) {
        List<Long> orderIds = salesOrderChainResolver.resolveExportOrders(filing).stream()
                .map(BizExportOrderBase::getId)
                .collect(Collectors.toList());
        if (orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> outboundIds = outboundDeliveryBaseMapper.selectList(
                        new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                                .in(WmsOutboundDeliveryBase::getOrderId, orderIds)
                                .eq(WmsOutboundDeliveryBase::getOrderType, OUTBOUND_ORDER_TYPE_EXPORT))
                .stream()
                .map(WmsOutboundDeliveryBase::getBillId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (outboundIds.isEmpty()) {
            return Collections.emptyList();
        }
        // 出库单主键 billId;结算单按源单类型 9(出库单)挂源单ID
        List<WmsSettlementBase> settlements = settlementBaseMapper.selectList(
                new LambdaQueryWrapper<WmsSettlementBase>()
                        .in(WmsSettlementBase::getSourceBillId, outboundIds)
                        .eq(WmsSettlementBase::getSourceBillType, SETTLEMENT_SOURCE_TYPE_OUTBOUND)
                        .eq(WmsSettlementBase::getDeleteFlag, 0)
                        .eq(WmsSettlementBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        List<FilingMaterialTarget> targets = new ArrayList<>(settlements.size());
        for (WmsSettlementBase settlement : settlements) {
            if (settlement.getSettlementId() == null) {
                continue;
            }
            FilingMaterialTarget target = new FilingMaterialTarget();
            target.setMaterialType(FilingMaterialTypeEnum.WAYBILL.getValue());
            target.setRelatedBillType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
            target.setRelatedBillId(settlement.getSettlementId());
            target.setRelatedBillNo(settlement.getBillCode());
            List<SysFileRelated> relateds = sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                    .eq(SysFileRelated::getObjType, FileObjTypeEnum.WMS_SETTLEMENT_ORDER.getObjType())
                    .eq(SysFileRelated::getObjId, settlement.getSettlementId()));
            for (SysFileRelated related : relateds) {
                target.addFile(related);
            }
            targets.add(target);
        }
        return targets;
    }
}
