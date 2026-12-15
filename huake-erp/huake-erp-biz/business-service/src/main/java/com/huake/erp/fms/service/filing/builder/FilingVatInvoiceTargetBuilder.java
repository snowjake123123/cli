package com.huake.erp.fms.service.filing.builder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsDeclaration;
import com.huake.erp.fms.dao.FmsInvoiceStubMapper;
import com.huake.erp.fms.entity.FmsInvoiceStub;
import com.huake.erp.fms.service.customs.FmsTaxRefundCustomsRelatedDocumentService;
import com.huake.erp.fms.customs.vo.resp.CustomsRelatedDocumentRespVo;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysFileRelated;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 类型 3 进项发票重建目标构建器。
 *
 * <p>关联链:票 → 电子报关单 → fms_tax_refund_customs_related_document
 * (relationType=INPUT_INVOICE_STUB——电子报关单模块的<b>现成实时视图</b>,内部链:
 * 出口订单 → 采购订单 → fms_input_invoice.rel_order_id → 发票存根)→
 * sys_file_related(objType=INVOICE_STUB(201),objId=存根ID)取存根原件。</p>
 *
 * <p>行:一存根一行(relatedBillType=INVOICE_STUB,relatedBillId=存根ID,relatedBillNo=发票号);
 * 文件:存根原件。</p>
 *
 * <p><b>口径(默认实现)</b>:关联视图行含核销明细维度(存根 × 核销明细),按 relationId
 * (存根ID)去重后每存根一行;原件挂载点对齐 BizPurchaseOrderTraceService 既有用法
 * (objType=INVOICE_STUB(201))。</p>
 *
 * <p>来源撬动点(方案 B 下全部无需埋点,重建自动感知):</p>
 * <ul>
 *   <li>存根原件新增/更换/删除 → 文件对齐增删;</li>
 *   <li>存根删除/发票换绑采购订单(rel_order_id 变更)→ 行集合变化;</li>
 *   <li>电子报关单 related_document 为实时视图,自动跟随上游,该模块无需任何动作。</li>
 * </ul>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Service
public class FilingVatInvoiceTargetBuilder implements FilingMaterialTargetBuilder {

    @Resource
    private FmsInvoiceStubMapper invoiceStubMapper;
    @Resource
    private FilingSalesOrderChainResolver salesOrderChainResolver;
    @Resource
    private FmsTaxRefundCustomsRelatedDocumentService relatedDocumentService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;

    @Override
    public FilingMaterialTypeEnum materialType() {
        return FilingMaterialTypeEnum.VAT_INVOICE;
    }

    @Override
    public List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing) {
        FmsTaxRefundCustomsDeclaration declaration = salesOrderChainResolver.resolveDeclaration(filing);
        if (declaration == null) {
            return Collections.emptyList();
        }
        // 复用电子报关单现成关联视图,取进项发票存根关系;视图含核销明细维度,按存根ID去重
        List<CustomsRelatedDocumentRespVo> relations = relatedDocumentService
                .listByDeclarationId(filing.getOrgId(), declaration.getId()).stream()
                .filter(item -> com.huake.erp.fms.customs.enums.CustomsRelatedDocumentTypeEnum.INPUT_INVOICE_STUB
                        .getValue().equals(item.getRelationType()))
                .collect(Collectors.toList());
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, CustomsRelatedDocumentRespVo> stubRelations = relations.stream()
                .filter(item -> item.getRelationId() != null)
                .collect(Collectors.toMap(CustomsRelatedDocumentRespVo::getRelationId,
                        Function.identity(), (a, b) -> a, LinkedHashMap::new));

        if (stubRelations.isEmpty()) {
            return Collections.emptyList();
        }
        List<FmsInvoiceStub> stubs = invoiceStubMapper.selectList(new LambdaQueryWrapper<FmsInvoiceStub>()
                .select(FmsInvoiceStub::getInvoiceStubId)
                .eq(FmsInvoiceStub::getOrgId, filing.getOrgId())
                .in(FmsInvoiceStub::getInvoiceStubId, stubRelations.keySet()));
        List<FilingMaterialTarget> targets = new ArrayList<>(stubs.size());
        for (FmsInvoiceStub stub : stubs) {
            Long stubId = stub.getInvoiceStubId();
            CustomsRelatedDocumentRespVo relation = stubRelations.get(stubId);
            FilingMaterialTarget target = new FilingMaterialTarget();
            target.setMaterialType(FilingMaterialTypeEnum.VAT_INVOICE.getValue());
            target.setRelatedBillType(BizSourceBillTypeEnum.INVOICE_STUB.getValue());
            target.setRelatedBillId(stubId);
            target.setRelatedBillNo(relation.getRelationNo());
            List<SysFileRelated> relateds = sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>()
                    .eq(SysFileRelated::getObjType, FileObjTypeEnum.INVOICE_STUB.getObjType())
                    .eq(SysFileRelated::getObjId, stubId));
            for (SysFileRelated related : relateds) {
                target.addFile(related);
            }
            targets.add(target);
        }
        return targets;
    }
}
