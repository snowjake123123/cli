package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资产处置单明细行响应
 * <p>
 * 原值/净值/残值是制单时点的档案快照，不随档案后续变动刷新；盈亏金额取明细落库值
 * {@code profit_loss_amount}（处置金额−净值，制单时前端传入，正数盘盈、负数盘亏）。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetDisposeDetailResp", description = "资产处置单明细行响应")
public class AssetDisposeDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id")
    private Long disposeDetailId;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("资产编码快照")
    private String assetCode;

    @ApiModelProperty("资产名称快照")
    private String assetName;

    @ApiModelProperty("规格型号快照")
    private String specModel;

    @ApiModelProperty("存放地点快照（只读）")
    private String location;

    @ApiModelProperty("原值（档案财务信息快照）")
    private BigDecimal originalValue;

    @ApiModelProperty("净值（档案财务信息快照）")
    private BigDecimal netValue;

    @ApiModelProperty("残值（档案财务信息快照）")
    private BigDecimal residualValue;

    @ApiModelProperty("处置金额")
    private BigDecimal disposeAmount;

    @ApiModelProperty("盈亏金额=处置金额−净值（前端传入）")
    private BigDecimal profitLossAmount;

    @ApiModelProperty("处置方式 1报废 2调拨 3出售 4捐赠 5投资出租 6置换")
    private Integer disposeMethod;

    @ApiModelProperty("处置原因 1长期闲置 2资产老化 3资产报废 4其他")
    private Integer disposeReason;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("资产分类id（前端选择，默认取档案首个末级分类）")
    private Long categoryId;

    @ApiModelProperty("资产分类名称，只显示末级分类（不拼父级路径）")
    private String categoryName;
}
