package com.huake.erp.asset.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 资产档案基础信息入参（asset_info + 分类关联）
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoBaseVo", description = "资产档案基础信息入参")
public class AssetInfoBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id，新增不传，修改必填")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.AssetInfoBaseVo.assetId}")
    private Long assetId;

    @ApiModelProperty("资产编号，新增不传=后端取号，传=自定义；修改时不传或传原值则保留原编号")
    private String billCode;

    @ApiModelProperty("资产名称")
    @NotNull(message = "{NotNull.AssetInfoBaseVo.assetName}")
    private String assetName;

    @ApiModelProperty("来源标准规格物品id，可为空（无标准物按普通档案建档）")
    private Long standardItemId;

    @ApiModelProperty("标准品名，前端从标准物页带出直传；不传则由后端按标准物品名带出，无标准物落空串")
    private String specName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("品牌")
    private String brand;

    @ApiModelProperty("制造厂商")
    private String manufacturer;

    @ApiModelProperty("计量单位（按名称）")
    private String meterUnitName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("资产分类id集合，非必填：不传、传空集合或只含 null 都归入初始化「未分组」")
    private List<Long> categoryIds;
}
