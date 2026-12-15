package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 调拨入库 SKU 在途系统批次下拉选项：按来源系统批次分组，嵌套该批次下的外部批次选项。
 *
 * <p>数据源为该调拨单关联出库货源的在途剩余量（继承型入库，批次继承自调拨出库货源），
 * 不是目的仓现存库存批次；选项携带剩余量供前端做"每批次对合计不超剩余"的行级校验。</p>
 *
 * @author 杨海生
 * @since 2026-09-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInBatchOptionRespVo", description = "调拨入库SKU在途系统批次下拉选项")
public class WmsTransferInBatchOptionRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 来源系统批次号，继承自调拨出库货源快照
     */
    @ApiModelProperty("来源系统批次号，继承自调拨出库货源快照")
    private String systemBatchNo;

    /**
     * 来源系统批次类型：1采购 2生产 3委外 4其他 5期初 6退货
     */
    @ApiModelProperty("来源系统批次类型：1采购 2生产 3委外 4其他 5期初 6退货")
    private Integer systemBatchType;

    /**
     * 该系统批次的当前在途剩余量合计
     */
    @ApiModelProperty("该系统批次的当前在途剩余量合计")
    private BigDecimal remainingQty;

    /**
     * 该系统批次下的外部批次选项；来源无外部批次时子行外部批次号为空串
     */
    @ApiModelProperty("该系统批次下的外部批次选项；来源无外部批次时子行外部批次号为空串")
    private List<WmsTransferInBatchExternalOptionRespVo> externalBatches;

}
