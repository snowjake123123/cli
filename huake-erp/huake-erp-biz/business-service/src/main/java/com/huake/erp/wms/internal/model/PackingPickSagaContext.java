package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 拣配包装单整单确认拣货的冻结业务上下文。
 *
 * <p>只保存 ERP 完成步骤需要的稳定身份、产品和 SKU 快照，不保存或重新解释前端提交报文。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class PackingPickSagaContext {

    /**
     * 拣配包装单 ID。
     */
    private Long packingId;

    /**
     * 拣配包装单编号快照。
     */
    private String packingCode;

    /**
     * 来源出运计划单 ID。
     */
    private Long sourceOrderId;

    /**
     * 生成出库单时使用的前置出运计划单 ID。
     */
    private Long invoiceOrderId;

    /**
     * 来源销售单类型；为空表示无需生成销售下游单据。
     */
    private Integer saleOrderType;

    /**
     * 来源销售单 ID 快照。
     */
    private List<Long> saleOrderIds;

    /**
     * 登记时全部拣配产品快照。
     */
    private List<WmsPackingProduct> productSnapshots;

    /**
     * 登记时全部拣配产品 SKU 快照。
     */
    private List<WmsPackingProductSkuInfo> productSkuSnapshots;

    /**
     * 是否工厂直发。
     */
    private Boolean factoryDirect;

    /**
     * ERP 完成步骤预期的拣配单旧状态。
     */
    private Integer expectedBillStatus;

    /**
     * 租户 ID，用于恢复任务下的单据锁。
     */
    private Long tenantId;

    /**
     * 组织 ID，用于恢复任务下的单据锁。
     */
    private Long orgId;
}
