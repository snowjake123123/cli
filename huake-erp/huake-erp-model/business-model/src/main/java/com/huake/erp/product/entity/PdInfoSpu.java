package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 产品spu表
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "pd_info_spu")
@ApiModel(value = "PdInfoSpu对象", description = "产品spu表")
public class PdInfoSpu extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "pd_id", type = IdType.ASSIGN_ID)
    private Long pdId;

    /**
     * 产品中文名称
     */
    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    /**
     * 产品英文名称
     */
    private String pdEnName;

    /**
     * 产品中文规格
     */
    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    /**
     * 产品英文规格
     */
    @ApiModelProperty(value = "产品英文规格")
    private String specsEnName;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * 产品中文型号
     */
    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 品牌id
     */
    @ApiModelProperty(value = "品牌id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long brandId;

    /**
     * 产品类型 0:在售 1:下架 2:回收站
     */
    @ApiModelProperty(value = "产品类型，0:在售 1:下架 2:回收站")
    private Integer pdType;

    @ApiModelProperty(value = "产品来源，0:新增 1:系统导入 2:睿贝导入")
    private Integer source;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty(value = "计量单位")
    @TableField(exist = false)
    private String meterUnitName;

    @ApiModelProperty("完善率")
    @TableField("perfection_rate")
    private String perfectionRate;

    @ApiModelProperty("sku流水号记录")
    private Integer skuNumRecord;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("主图")
    @TableField(exist = false)
    private String mainImage;

    @ApiModelProperty("是否已存在")
    @TableField(exist = false)
    private Boolean isExist = Boolean.FALSE;
}
