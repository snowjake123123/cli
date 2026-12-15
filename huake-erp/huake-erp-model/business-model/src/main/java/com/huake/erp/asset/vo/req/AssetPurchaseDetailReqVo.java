package com.huake.erp.asset.vo.req;

import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 资产采购单明细行入参
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetPurchaseDetailReqVo", description = "资产采购单明细行入参")
public class AssetPurchaseDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id，每次提交覆盖式重建，前端可原样带回也可能被后端重新生成")
    private Long purchaseDetailId;

    @ApiModelProperty("来源标准规格物品id，可为空")
    private Long standardItemId;

    @ApiModelProperty("资产名称（标准物带出后可改）")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.AssetPurchaseDetailReqVo.assetName}")
    private String assetName;

    @ApiModelProperty("标准品名（标准物带出后可改）")
    private String specName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("资产分类id集合，提交时至少一个")
    private List<Long> categoryIds;

    @ApiModelProperty("采购数量（正整数，提交时须大于 0）")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.AssetPurchaseDetailReqVo.purchaseNum}")
    private Integer purchaseNum;

    @ApiModelProperty("计量单位（按名称）")
    private String meterUnitName;

    @ApiModelProperty("采购单价（前端直传，后端不复算）")
    private BigDecimal purchasePrice;

    @ApiModelProperty("采购金额=数量×单价（前端直传，后端不复算不校验勾稽）")
    private BigDecimal purchaseAmount;

    @ApiModelProperty("备注")
    private String remark;
}
