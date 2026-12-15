package com.huake.erp.fms.service.customs;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsRelatedDocument;
import com.huake.erp.fms.customs.enums.CustomsRelatedDocumentTypeEnum;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentRespVo;
import com.huake.erp.fms.dao.FmsTaxRefundCustomsRelatedDocumentMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillRespDto;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 电子报关单单据级关联关系服务。
 */
@Service
public class FmsTaxRefundCustomsRelatedDocumentService {

    @Resource
    private FmsTaxRefundCustomsRelatedDocumentMapper relatedDocumentMapper;
    @Resource
    private CustomsStockEntrySourceResolver stockEntrySourceResolver;

    /**
     * 按报关单的合同集合幂等同步系统报关单证和发票存根关联。
     * 关联关系与商品匹配解耦，即使商品未匹配成功，也保留可追溯的单据关联。
     * 已存在且未变化的关系保留原主键，只有新增关系插入、失效关系逻辑删除。
     */
    public List<CustomsRelatedDocumentRespVo> replaceByContractNos(
            FmsTaxRefundCustomsDeclaration declaration,
            List<String> contractNos,
            SecurityUserInfo user) {
        return replace(declaration, contractNos, null, user);
    }

    /**
     * 按人工选择的销售订单幂等同步单据级关联。库存采购链路由 Mapper 统一追溯，
     * 不要求采购订单存在 sale_order_id。
     */
    public List<CustomsRelatedDocumentRespVo> replaceBySalesOrderIds(
            FmsTaxRefundCustomsDeclaration declaration,
            List<Long> salesOrderIds,
            SecurityUserInfo user) {
        return replace(declaration, null, salesOrderIds, user);
    }

    private List<CustomsRelatedDocumentRespVo> replace(
            FmsTaxRefundCustomsDeclaration declaration,
            List<String> contractNos,
            List<Long> salesOrderIds,
            SecurityUserInfo user) {
        List<CustomsRelatedDocumentRespVo> existingRelations = relatedDocumentMapper.selectByDeclarationId(
                user.getOrgId(), declaration.getId());
        // 软删除记录也参与复用判断。否则同一关系反复失效/恢复后会不断新增历史行，
        // 下一次再次软删除时会与 delete_flag = 1 的历史行冲突。
        List<FmsTaxRefundCustomsRelatedDocument> allRelations = relatedDocumentMapper
                .selectAllByDeclarationId(user.getOrgId(), declaration.getId());
        if ((contractNos == null || contractNos.isEmpty())
                && (salesOrderIds == null || salesOrderIds.isEmpty())) {
            retireRelations(user.getOrgId(), user.getTenantId(), existingRelations, allRelations);
            clearSnapshot(declaration);
            return List.of();
        }

        // 库存服务拆分后，库存回溯来源由库存微服务按出口销售订单批量解析
        // （销售订单, 采购入库单）映射传入，Mapper 不再直查库存流水表。
        List<SalesOrderEntryBillRespDto> stockEntrySources = stockEntrySourceResolver.resolve(
                user.getOrgId(), contractNos, salesOrderIds);
        List<CustomsRelatedDocumentRespVo> sourceRelations = relatedDocumentMapper
                .findByContractNos(user.getOrgId(), contractNos, salesOrderIds, stockEntrySources);
        Map<String, CustomsRelatedDocumentRespVo> distinctRelations = new LinkedHashMap<>();
        for (CustomsRelatedDocumentRespVo relation : sourceRelations) {
            if (relation.getRelationType() == null || relation.getRelationId() == null) {
                continue;
            }
            String key = relation.getRelationType() + ":" + relation.getRelationId();
            distinctRelations.putIfAbsent(key, relation);
        }

        Map<String, CustomsRelatedDocumentRespVo> existingByKey = existingRelations.stream()
                .filter(item -> item.getRelationType() != null && item.getRelationId() != null)
                .collect(Collectors.toMap(this::relationKey, item -> item, (left, right) -> left,
                        LinkedHashMap::new));
        List<Long> staleIds = existingRelations.stream()
                .filter(item -> !distinctRelations.containsKey(relationKey(item)))
                .map(CustomsRelatedDocumentRespVo::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        retireRelations(user.getOrgId(), user.getTenantId(), existingRelations, allRelations, staleIds);

        List<CustomsRelatedDocumentRespVo> relations = new ArrayList<>(distinctRelations.values());
        Map<String, FmsTaxRefundCustomsRelatedDocument> deletedByKey = allRelations.stream()
                .filter(item -> Objects.equals(item.getDeleteFlag(), 1))
                .filter(item -> item.getRelationType() != null && item.getRelationId() != null)
                .collect(Collectors.toMap(this::relationKey, item -> item, (left, right) -> left,
                        LinkedHashMap::new));
        int sortNo = 1;
        for (CustomsRelatedDocumentRespVo relation : relations) {
            CustomsRelatedDocumentRespVo existing = existingByKey.get(relationKey(relation));
            if (existing != null) {
                relation.setId(existing.getId());
                relation.setSortNo(existing.getSortNo() == null ? sortNo : existing.getSortNo());
                continue;
            }
            FmsTaxRefundCustomsRelatedDocument deleted = deletedByKey.get(relationKey(relation));
            if (deleted != null) {
                deleted.setRelationNo(relation.getRelationNo());
                deleted.setSourceDocumentId(relation.getSourceDocumentId());
                deleted.setSourceSalesOrderId(relation.getSourceSalesOrderId());
                deleted.setSourceContractNo(relation.getSourceContractNo());
                deleted.setSortNo(sortNo++);
                deleted.setDeleteFlag(0);
                relatedDocumentMapper.restoreById(deleted);
                relation.setId(deleted.getId());
                relation.setSortNo(deleted.getSortNo());
                continue;
            }
            FmsTaxRefundCustomsRelatedDocument entity = new FmsTaxRefundCustomsRelatedDocument();
            entity.setId(IdWorker.getId());
            entity.setTenantId(user.getTenantId());
            entity.setOrgId(user.getOrgId());
            entity.setCustomsDeclarationId(declaration.getId());
            entity.setRelationType(relation.getRelationType());
            entity.setRelationId(relation.getRelationId());
            entity.setRelationNo(relation.getRelationNo());
            entity.setSourceDocumentId(relation.getSourceDocumentId());
            entity.setSourceSalesOrderId(relation.getSourceSalesOrderId());
            entity.setSourceContractNo(relation.getSourceContractNo());
            entity.setSortNo(sortNo++);
            entity.setDeleteFlag(0);
            relatedDocumentMapper.insert(entity);
            relation.setId(entity.getId());
            relation.setSortNo(entity.getSortNo());
        }
        fillSnapshot(declaration, relations);
        return relations;
    }

    public List<CustomsRelatedDocumentRespVo> listByDeclarationId(Long orgId, Long declarationId) {
        return relatedDocumentMapper.selectByDeclarationId(orgId, declarationId);
    }

    public List<CustomsRelatedDocumentRespVo> listByDeclarationIds(Long orgId, List<Long> declarationIds) {
        if (declarationIds == null || declarationIds.isEmpty()) {
            return List.of();
        }
        return relatedDocumentMapper.selectByDeclarationIds(orgId, declarationIds);
    }

    public void logicalDeleteByDeclarationIds(Long orgId, List<Long> declarationIds) {
        if (declarationIds != null && !declarationIds.isEmpty()) {
            relatedDocumentMapper.logicalDeleteByDeclarationIds(orgId, declarationIds);
        }
    }

    public void physicalDeleteByDeclarationIds(Long orgId, Long tenantId, List<Long> declarationIds) {
        if (declarationIds != null && !declarationIds.isEmpty()) {
            relatedDocumentMapper.physicalDeleteByDeclarationIds(orgId, tenantId, declarationIds);
        }
    }

    private String relationKey(CustomsRelatedDocumentRespVo relation) {
        return relation.getRelationType() + ":" + relation.getRelationId();
    }

    private String relationKey(FmsTaxRefundCustomsRelatedDocument relation) {
        return relation.getRelationType() + ":" + relation.getRelationId();
    }

    private void retireRelations(Long orgId, Long tenantId,
                                 List<CustomsRelatedDocumentRespVo> activeRelations,
                                 List<FmsTaxRefundCustomsRelatedDocument> allRelations) {
        List<Long> activeIds = activeRelations.stream()
                .map(CustomsRelatedDocumentRespVo::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        retireRelations(orgId, tenantId, activeRelations, allRelations, activeIds);
    }

    /**
     * 关联表不是审计表，审计由 customs_status_log 保存。
     * 当待失效关系已经存在同键软删除历史时，直接物理删除当前有效行，
     * 避免把 delete_flag 从 0 更新为 1 时撞上唯一索引；没有历史冲突的行仍保留软删除语义。
     */
    private void retireRelations(Long orgId, Long tenantId,
                                 List<CustomsRelatedDocumentRespVo> activeRelations,
                                 List<FmsTaxRefundCustomsRelatedDocument> allRelations,
                                 List<Long> candidateIds) {
        Map<String, FmsTaxRefundCustomsRelatedDocument> deletedByKey = allRelations.stream()
                .filter(item -> Objects.equals(item.getDeleteFlag(), 1))
                .filter(item -> item.getRelationType() != null && item.getRelationId() != null)
                .collect(Collectors.toMap(this::relationKey, item -> item, (left, right) -> left,
                        LinkedHashMap::new));
        Map<Long, String> activeKeyById = activeRelations.stream()
                .filter(item -> item.getId() != null)
                .collect(Collectors.toMap(CustomsRelatedDocumentRespVo::getId, this::relationKey,
                        (left, right) -> left));
        List<Long> physicalIds = candidateIds.stream()
                .filter(id -> deletedByKey.containsKey(activeKeyById.get(id)))
                .collect(Collectors.toList());
        List<Long> logicalIds = candidateIds.stream()
                .filter(id -> !physicalIds.contains(id))
                .collect(Collectors.toList());
        if (!physicalIds.isEmpty()) {
            relatedDocumentMapper.physicalDeleteByIds(orgId, tenantId, physicalIds);
        }
        if (!logicalIds.isEmpty()) {
            relatedDocumentMapper.logicalDeleteByIds(orgId, logicalIds);
        }
    }

    private void clearSnapshot(FmsTaxRefundCustomsDeclaration declaration) {
        declaration.setSystemCustomsNo(null);
        declaration.setOutputInvoiceNo(null);
        declaration.setInputInvoiceNo(null);
    }

    private void fillSnapshot(FmsTaxRefundCustomsDeclaration declaration,
                              List<CustomsRelatedDocumentRespVo> relations) {
        declaration.setSystemCustomsNo(joinNo(relations,
                CustomsRelatedDocumentTypeEnum.SYSTEM_CUSTOMS_DOCUMENT.getValue()));
        declaration.setOutputInvoiceNo(joinNo(relations,
                CustomsRelatedDocumentTypeEnum.OUTPUT_INVOICE_STUB.getValue()));
        declaration.setInputInvoiceNo(joinNo(relations,
                CustomsRelatedDocumentTypeEnum.INPUT_INVOICE_STUB.getValue()));
    }

    private String joinNo(List<CustomsRelatedDocumentRespVo> relations, String relationType) {
        return relations.stream()
                .filter(item -> relationType.equals(item.getRelationType()))
                .map(CustomsRelatedDocumentRespVo::getRelationNo)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .collect(Collectors.joining(","));
    }
}
