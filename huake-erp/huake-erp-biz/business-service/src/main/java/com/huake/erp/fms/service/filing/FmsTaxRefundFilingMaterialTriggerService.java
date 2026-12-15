package com.huake.erp.fms.service.filing;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.fms.customsgoods.entity.FmsTaxRefundCustomsGoodsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsDeclarationMapper;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsGoodsDeclarationMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsRelatedDocument;
import com.huake.erp.fms.customs.enums.CustomsRelatedDocumentTypeEnum;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsRelatedDocumentMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialMapper;
import com.huake.erp.fms.dao.FmsCollectionClaimRelateMapper;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterial;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.wms.dao.WmsSettlementBaseMapper;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsSalesOrderRelMapper;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 按来源变更定位受影响的备案票及资料行。 */
@Service
@RequiredArgsConstructor
public class FmsTaxRefundFilingMaterialTriggerService {

    private final FmsTaxRefundFilingMaterialSyncService materialSyncService;
    private final FmsTaxRefundCustomsSalesOrderRelMapper salesOrderRelMapper;
    private final FmsTaxRefundCustomsDeclarationMapper customsDeclarationMapper;
    private final BizPurchaseOrderBaseMapper purchaseOrderBaseMapper;
    private final FmsTaxRefundCustomsGoodsDeclarationMapper goodsDeclarationMapper;
    private final FmsTaxRefundCustomsRelatedDocumentMapper relatedDocumentMapper;
    private final FmsTaxRefundFilingMaterialMapper materialMapper;
    private final FmsCollectionClaimRelateMapper claimRelateMapper;
    private final WmsSettlementBaseMapper settlementMapper;
    private final WmsOutboundDeliveryBaseMapper outboundMapper;

    public void syncOnRegistered(Collection<String> customsNos, Long orgId) {
        syncTickets(customsNos, orgId, null, Collections.emptySet());
    }

    /** 覆盖申报批次后，重新对齐受影响备案票下的退税申报表。 */
    public void syncOnRefundDeclarationCovered(Collection<String> customsNos, Long orgId) {
        syncTickets(customsNos, orgId, FilingMaterialTypeEnum.REFUND_SUMMARY, Collections.emptySet());
    }

    public void syncOnCustomsDeclarationMatched(Collection<String> customsNos) {
        syncOnRegistered(customsNos, SecurityUtil.getUser().getOrgId());
    }

    public void syncOnExportOrderLinksChanged(Collection<Long> orderIds, Long orgId) {
        syncOnRegistered(resolveByExportOrderIds(orgId, orderIds), orgId);
    }

    public void syncOnSourceAttachmentChanged(Integer objType, Collection<Long> objIds) {
        if (CollUtil.isEmpty(objIds)) {
            return;
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (FileObjTypeEnum.EXPORT_ORDER.getObjType().equals(objType)) {
            syncDocuments(FilingMaterialTypeEnum.SALES_CONTRACT, objIds, orgId);
        } else if (FileObjTypeEnum.PURCHASE_ORDER.getObjType().equals(objType)) {
            syncDocuments(FilingMaterialTypeEnum.PURCHASE_CONTRACT, objIds, orgId);
        } else if (FileObjTypeEnum.GOODS_CUSTOMS_ORIGINAL.getObjType().equals(objType)) {
            syncDocuments(FilingMaterialTypeEnum.CUSTOMS_ORIGINAL, objIds, orgId);
        } else if (FileObjTypeEnum.INVOICE_STUB.getObjType().equals(objType)) {
            syncDocuments(FilingMaterialTypeEnum.VAT_INVOICE, objIds, orgId);
        } else if (FileObjTypeEnum.WMS_SETTLEMENT_ORDER.getObjType().equals(objType)) {
            syncDocuments(FilingMaterialTypeEnum.WAYBILL, objIds, orgId);
        }
    }

    public void syncDocuments(FilingMaterialTypeEnum type, Collection<Long> objIds, Long orgId) {
        if (CollUtil.isEmpty(objIds) || orgId == null) {
            return;
        }
        Set<String> customsNos = new HashSet<>(resolveCurrentTickets(type, objIds, orgId));
        // 旧资料行可反查已删除及已换绑的单据。
        materialMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                        .select(FmsTaxRefundFilingMaterial::getCustomsNo)
                        .eq(FmsTaxRefundFilingMaterial::getOrgId, orgId)
                        .eq(FmsTaxRefundFilingMaterial::getMaterialType, type.getValue())
                        .eq(FmsTaxRefundFilingMaterial::getManualFlag, 0)
                        .in(FmsTaxRefundFilingMaterial::getRelatedBillId, objIds))
                .forEach(row -> customsNos.add(row.getCustomsNo()));
        syncTickets(customsNos, orgId, type, objIds);
    }

    private Set<String> resolveCurrentTickets(FilingMaterialTypeEnum type, Collection<Long> ids, Long orgId) {
        switch (type) {
            case SALES_CONTRACT:
                return resolveByExportOrderIds(orgId, ids);
            case PURCHASE_CONTRACT:
                List<Long> exportOrderIds = purchaseOrderBaseMapper.selectBatchIds(ids).stream()
                        .map(BizPurchaseOrderBase::getSaleOrderId).filter(Objects::nonNull).distinct().toList();
                return resolveByExportOrderIds(orgId, exportOrderIds);
            case CUSTOMS_ORIGINAL:
                return goodsDeclarationMapper.selectBatchIds(ids).stream()
                        .filter(goods -> orgId.equals(goods.getOrgId()))
                        .map(FmsTaxRefundCustomsGoodsDeclaration::getCustomsNo).collect(Collectors.toSet());
            case VAT_INVOICE:
                List<Long> declarationIds = relatedDocumentMapper.selectList(
                                new LambdaQueryWrapper<FmsTaxRefundCustomsRelatedDocument>()
                                        .select(FmsTaxRefundCustomsRelatedDocument::getCustomsDeclarationId)
                                        .eq(FmsTaxRefundCustomsRelatedDocument::getOrgId, orgId)
                                        .eq(FmsTaxRefundCustomsRelatedDocument::getRelationType,
                                                CustomsRelatedDocumentTypeEnum.INPUT_INVOICE_STUB.getValue())
                                        .in(FmsTaxRefundCustomsRelatedDocument::getRelationId, ids))
                        .stream().map(FmsTaxRefundCustomsRelatedDocument::getCustomsDeclarationId).distinct().toList();
                return resolveByDeclarationIds(orgId, declarationIds);
            case RECEIPT_VOUCHER:
                List<Long> claimOrderIds = claimRelateMapper.selectList(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                                .eq(FmsCollectionClaimRelate::getSourceOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                                .in(FmsCollectionClaimRelate::getOrderId, ids))
                        .stream().map(FmsCollectionClaimRelate::getRelatedOrderId)
                        .filter(Objects::nonNull).distinct().toList();
                return resolveByExportOrderIds(orgId, claimOrderIds);
            case WAYBILL:
                List<Long> outboundIds = settlementMapper.selectBatchIds(ids).stream()
                        .filter(settlement -> orgId.equals(settlement.getOrgId()))
                        .filter(settlement -> BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue().equals(settlement.getSourceBillType()))
                        .map(WmsSettlementBase::getSourceBillId).filter(Objects::nonNull).distinct().toList();
                if (outboundIds.isEmpty()) {
                    return Collections.emptySet();
                }
                List<Long> shipmentOrderIds = outboundMapper.selectBatchIds(outboundIds).stream()
                        .filter(outbound -> orgId.equals(outbound.getOrgId()))
                        .filter(outbound -> BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(outbound.getOrderType()))
                        .map(WmsOutboundDeliveryBase::getOrderId).filter(Objects::nonNull).distinct().toList();
                return resolveByExportOrderIds(orgId, shipmentOrderIds);
            default:
                return Collections.emptySet();
        }
    }

    private void syncTickets(Collection<String> customsNos, Long orgId, FilingMaterialTypeEnum type,
                             Collection<Long> documentIds) {
        if (CollUtil.isEmpty(customsNos)) {
            return;
        }
        // 同一批次按固定顺序锁定备案主记录。
        for (String customsNo : customsNos.stream().filter(StrUtil::isNotBlank).distinct().sorted().toList()) {
            materialSyncService.sync(customsNo, orgId, type, documentIds);
        }
    }

    private Set<String> resolveByExportOrderIds(Long orgId, Collection<Long> orderIds) {
        if (orderIds.isEmpty()) {
            return Collections.emptySet();
        }
        List<Long> declarationIds = salesOrderRelMapper.selectDeclarationIdsBySalesOrderIds(
                orgId, new ArrayList<>(orderIds));
        return resolveByDeclarationIds(orgId, declarationIds);
    }

    private Set<String> resolveByDeclarationIds(Long orgId, Collection<Long> declarationIds) {
        if (declarationIds.isEmpty()) {
            return Collections.emptySet();
        }
        return customsDeclarationMapper.selectBatchIds(declarationIds).stream()
                .filter(declaration -> orgId.equals(declaration.getOrgId()))
                .map(FmsTaxRefundCustomsDeclaration::getCustomsNo)
                .filter(StrUtil::isNotBlank).collect(Collectors.toSet());
    }
}
