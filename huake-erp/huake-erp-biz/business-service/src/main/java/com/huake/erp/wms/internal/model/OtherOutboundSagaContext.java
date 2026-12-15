package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 盘亏其它出库 Saga 的不可变业务上下文。
 *
 * <p>动作 25 成功后的成本和单据完成步骤只使用这里的订单、产品和操作号快照，
 * 不重新读取可变的提交报文。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Getter
@Setter
public class OtherOutboundSagaContext {

    /** 其它出库单快照。 */
    private WmsOtherOutOrder order;

    /** 其它出库产品及批次仓位快照。 */
    private List<WmsOtherOutProduct> products;

    /** 动作 25 的稳定操作号。 */
    private String operationId;

    /** 登记时旧业务状态。 */
    private Integer oldBillStatus;

    /** 登记时旧流程状态。 */
    private Integer oldFlowState;
}
