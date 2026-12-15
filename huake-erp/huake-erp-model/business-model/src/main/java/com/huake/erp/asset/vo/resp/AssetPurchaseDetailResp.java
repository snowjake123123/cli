package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 资产采购单明细行响应
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetPurchaseDetailResp", description = "资产采购单明细行响应")
public class AssetPurchaseDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id")
    private Long purchaseDetailId;

    @ApiModelProperty("来源标准规格物品id")
    private Long standardItemId;

    @ApiModelProperty("资产名称")
    private String assetName;

    @ApiModelProperty("标准品名")
    private String specName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("采购数量")
    private Integer purchaseNum;

    @ApiModelProperty("累计已入库数量（只读回写）")
    private Integer enteredNum;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("采购单价")
    private BigDecimal purchasePrice;

    @ApiModelProperty("采购金额")
    private BigDecimal purchaseAmount;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("资产分类id集合")
    private List<Long> categoryIds = new ArrayList<>();

    @ApiModelProperty("资产分类名称，只显示末级分类（父子同挂时父级不展示），多分类以英文逗号分隔")
    private String categoryNames;
}
