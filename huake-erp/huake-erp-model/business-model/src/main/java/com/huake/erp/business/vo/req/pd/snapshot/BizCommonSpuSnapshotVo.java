package com.huake.erp.business.vo.req.pd.snapshot;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 产品SPU快照公用字段 VO
 *
 * @author xiaokang
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "BizCommonSpuSnapshotVo 对象", description = "产品SPU快照公用字段 VO")
public class BizCommonSpuSnapshotVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("spu快照ID")
    private Long spuSnapshotId;

    @TableField(exist = false)
    @ApiModelProperty(value = "订单ID")
    private Long snapshotOrderId;

    @TableField(exist = false)
    @ApiModelProperty(value = "订单类型")
    private Integer snapshotOrderType;

    @ApiModelProperty(value = "产品ID")
    @TableField(exist = false)
    private Long pdId;

    @TableField(exist = false)
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @TableField(exist = false)
    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @TableField(exist = false)
    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    @TableField(exist = false)
    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @TableField(exist = false)
    @ApiModelProperty(value = "产品英文规格")
    private String specsEnName;

    @TableField(exist = false)
    @ApiModelProperty(name = "产品中文型号")
    private String pdCnModel;

    @TableField(exist = false)
    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    @TableField(exist = false)
    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @TableField(exist = false)
    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty("单位符号")
    @TableField(exist = false)
    private String meterUnitSymbol;

    @TableField(exist = false)
    @ApiModelProperty("品牌ID")
    private Long brandId;

    @TableField(exist = false)
    @ApiModelProperty("品牌中文名称")
    private String brandNameCn;

    @TableField(exist = false)
    @ApiModelProperty("品牌英文名称")
    private String brandNameEn;

    @TableField(exist = false)
    @ApiModelProperty(value = "原产国家")
    private Long countryId;

    @TableField(exist = false)
    @ApiModelProperty(value = "原产地")
    private String placeOrigin;

    @TableField(exist = false)
    @ApiModelProperty(value = "保质期")
    private Integer sellByDate;

    @TableField(exist = false)
    @ApiModelProperty(value = "保质期类型，-计量单位")
    private String sellDateUnit;

    @TableField(exist = false)
    @ApiModelProperty(value = "产品备注")
    private String pdRemark;

    @ApiModelProperty(value = "产品主图缩略图")
    @TableField(exist = false)
    private String pdMainPath;


}
