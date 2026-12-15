package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serializable;
import java.util.List;

/**
 * 调拨入库落位保存入参：目标集合覆盖语义；SKU 维度保存时以作用域批次对收敛覆盖范围
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInPlacementSaveReqVo", description = "调拨入库落位保存入参")
public class WmsTransferInPlacementSaveReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Valid
    @ApiModelProperty("目标落位集合；批次开启按 SKU 保存时空集合=清空作用域批次对草稿，按来源明细保存与批次关闭时空集合=清空对应范围草稿")
    private List<WmsTransferInPlacementSaveItemReqVo> placementItems;

    @Valid
    @ApiModelProperty("产品仓库仓位调拨数量；兼容老前端字段，优先级低于 placementItems")
    private List<WmsTransferInPlacementSaveItemReqVo> productDetails;

    /**
     * 保存作用域系统批次号；批次开关开启且按 SKU 保存时必填，
     * 本次保存只覆盖该批次对的落位草稿，其他批次对草稿不动
     */
    @ApiModelProperty("保存作用域系统批次号；批次开关开启且按 SKU 保存时必填，本次保存只覆盖该批次对的落位草稿，其他批次对草稿不动")
    private String scopeSystemBatchNo;

    /**
     * 保存作用域外部批次号；允许空串（来源无外部批次）；批次开关关闭时忽略
     */
    @ApiModelProperty("保存作用域外部批次号；允许空串（来源无外部批次）；批次开关关闭时忽略")
    private String scopeExternalBatchNo;

    @ApiModelProperty("来源调拨出库货源明细 ID（路径参数，仅文档声明）")
    private Long sourceTransferDetailId;

    @ApiModelProperty("来源调拨出库货源稳定键（仅文档声明，前端不得提交）")
    private String sourceLineKey;

    @ApiModelProperty("调拨入库单 id（仅文档声明，服务端以路径参数为准）")
    private Long inOrderId;

}
