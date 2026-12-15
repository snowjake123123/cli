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
 * 资产标准规格物品新增/修改入参
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetStandardItemReqVo", description = "资产标准规格物品新增/修改入参")
public class AssetStandardItemReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("标准规格物品id，新增不传，修改必填")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.AssetStandardItemReqVo.standardItemId}")
    private Long standardItemId;

    @ApiModelProperty("标准规格编码，新增可不传（不传由编码规则取号），修改不支持改号")
    private String billCode;

    @ApiModelProperty("标准品名")
    private String specName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("计量单位（按名称，同产品档案做法）")
    private String meterUnitName;

    @ApiModelProperty("资产分类id集合，至少一个")
    private List<Long> categoryIds;

    @ApiModelProperty("备注")
    private String remark;
}
