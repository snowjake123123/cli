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
 * 资产入库单明细行入参
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetEntryDetailReqVo", description = "资产入库单明细行入参")
public class AssetEntryDetailReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("明细行id，每次提交覆盖式重建，前端可原样带回也可能被后端重新生成")
    private Long entryDetailId;

    @ApiModelProperty("来源标准规格物品id，可为空")
    private Long standardItemId;

    @ApiModelProperty("标准品名（标准物带出后可改）")
    private String specName;

    @ApiModelProperty("资产名称（标准物带出后可改）")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.AssetEntryDetailReqVo.assetName}")
    private String assetName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("资产分类id集合，提交时至少一个")
    private List<Long> categoryIds;

    @ApiModelProperty("采购数量（采购单带出，只读，后端按采购明细覆盖）")
    private Integer purchaseNum;

    @ApiModelProperty("入库数量（非负；允许空，整单至少一行大于 0，且不大于采购未入库数量）")
    private Integer qty;

    @ApiModelProperty("计量单位（按名称）")
    private String meterUnitName;

    @ApiModelProperty("单价（前端直传，后端不复算）")
    private BigDecimal price;

    @ApiModelProperty("入库总金额（前端直传，后端不复算不校验勾稽）")
    private BigDecimal totalAmount;

    @ApiModelProperty("存放地点（建档时写入档案）")
    private String location;

    @ApiModelProperty("对应采购明细id（采购单生成行必填，采购单生成行不可增删改）")
    private Long purchaseDetailId;

    @ApiModelProperty("件级SN集合，逐个元素对应第 1..N 件；不做唯一性与条数校验，元素数少于入库数量时不足的件留空")
    private List<String> snList;
}
