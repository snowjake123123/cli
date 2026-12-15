package com.huake.erp.pm.vo.resp;

import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 委外的仓库仓位信息查看（外层产品信息与数量汇总，SKU 维度明细下沉页签）
 *
 * @author heyangyang
 * @since 2025-09-08
 */

@Getter
@Setter
@ToString
@ApiModel(value = "PmOutsourcingWarehouseRespVo", description = "委外的仓库仓位信息查看")
public class PmOutsourcingWarehouseRespVo implements Serializable {

    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    private String pdCnName;

    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    /**
     * 供货商名称（SKU 主数据一致时取值，不一致为空）
     */
    @ApiModelProperty("供货商名称（SKU 主数据一致时取值，不一致为空）")
    private String supplierName;

    /**
     * 订单数量（委外订单物料行应发料数量）
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    /**
     * 发货数量。
     * 仅在下游委外出库单全部完成后赋值，取已完成出库单物料行 send_num 合计（真实出库事实）；
     * 尚无出库单或出库未完成时保持空，由前端展示为"-"
     */
    @ApiModelProperty("发货数量（出库单全部完成后为确认出库量合计，否则为空）")
    private BigDecimal shipmentNum;

    /**
     * 拣配数量。
     * 取已完成拣配单物料行 send_num 合计（真实累计拣配量，出库完成后不归零）；
     * 尚无完成拣配时保持空，由前端展示为"-"
     */
    @ApiModelProperty("拣配数量（已完成拣配单确认拣配量合计，尚无完成拣配时为空）")
    private BigDecimal pickedQuantity;

    /**
     * 已分配数量（未拣加已拣待发）
     */
    @ApiModelProperty("已分配数量（未拣加已拣待发）")
    private BigDecimal allocatedQuantity;

    /**
     * 待分配数量（发料需求减已分配，不足取0）
     */
    @ApiModelProperty("待分配数量（发料需求减已分配，不足取0）")
    private BigDecimal unallocatedQuantity;

    /**
     * SKU 页签列表，每页签携带该 SKU 的仓库仓位批次分配明细
     */
    @ApiModelProperty("SKU 页签列表，每页签携带该 SKU 的仓库仓位批次分配明细")
    private List<WmsAllocatedInventorySkuTabRespVo> skuTabs;

}
