package com.huake.erp.wms.internal.model;

import com.huake.erp.wms.api.dto.PickAndOutboundConfirmItemDto;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 电商出库 SKU 行转换结果。
 *
 * <p>同一份不可变 SKU 快照同时用于动作 14 请求和动作 14 成功后的成本结转。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Getter
@Setter
public class EcommerceOutboundCostLines {

    /** 动作 14 的拣货并出库明细。 */
    private List<PickAndOutboundConfirmItemDto> items;

    /** 成本结转预期行。 */
    private List<CostExpectedLine> expectedLines;

    /** 业务金额输入行。 */
    private List<CostBusinessAmountLine> amountLines;
}
