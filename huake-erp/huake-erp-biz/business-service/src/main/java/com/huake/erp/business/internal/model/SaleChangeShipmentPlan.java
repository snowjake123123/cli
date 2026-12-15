package com.huake.erp.business.internal.model;

import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import java.util.List;
import java.util.Map;

/**
 * 审批时保存的出运数量和需要删除重建的普通出运计划单；保留已出库和直发相关单据。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param invoices 原销售关联的出运计划单基本信息，用于核对来源及同步金额
 * @param products 原出运产品及SKU明细
 * @param skuTargets 未完成出运SKU行变更后的最终数量
 * @param packingProducts 受影响的普通拣配产品目标
 * @param packingSkus 受影响的普通拣配SKU目标
 * @param outboundProducts 受影响未完成普通出库产品目标
 * @param outboundSkus 受影响未完成普通出库SKU目标
 * @param approvals 需要查询并取消审批的单据类型及ID集合
 * @param invoiceRebuilds 无直发、无未冲销出库量的旧出运计划单ID；删除旧单及下游后只重建出运计划单
 * @param packingCancellations 保留的出运计划单下，本次减量后整单归零的普通拣配单ID
 * @param inspectionSkus 通过预检查后冻结的正量减量检验批次目标
 */
public record SaleChangeShipmentPlan(List<WmsInvoiceBase> invoices, List<WmsInvoiceProduct> products,
                                    List<WmsInvoiceProductSku> skuTargets, List<WmsPackingProduct> packingProducts,
                                    List<WmsPackingProductSkuInfo> packingSkus,
                                    List<WmsOutboundDeliveryProduct> outboundProducts,
                                    List<WmsOutboundDeliveryProductSku> outboundSkus,
                                    Map<Integer, List<Long>> approvals,
                                    List<Long> invoiceRebuilds,
                                    List<Long> packingCancellations, List<WmsOutQualityInspectionProductSku> inspectionSkus) {

    /**
     * 兼容部署前已登记的任务，旧任务继续使用原清理范围。
     */
    public SaleChangeShipmentPlan {
        invoiceRebuilds = invoiceRebuilds == null ? List.of() : invoiceRebuilds;
        packingCancellations = packingCancellations == null ? List.of() : packingCancellations;
        inspectionSkus = inspectionSkus == null ? List.of() : inspectionSkus;
    }
}
