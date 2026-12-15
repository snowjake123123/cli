package com.huake.erp.business.entity.pd.snapshot;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 订单SPU产品快照表
 *
 * @author xiaokang
 * @since 2025-04-21
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName(value = "biz_product_spu_snapshot")
@ApiModel(value = "BizProductSpuSnapshot 对象", description = "订单SPU产品快照表")
public class BizProductSpuSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "spu_snapshot_id", type = IdType.ASSIGN_ID)
    private Long spuSnapshotId;

    /**
     * 订单ID
     */
    @ApiModelProperty(value = "订单ID")
    private Long snapshotOrderId;

    /**
     * 订单类型
     */
    @ApiModelProperty(value = "订单类型")
    private Integer snapshotOrderType;

    /**
     * 产品ID
     */
    @ApiModelProperty(value = "产品ID")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * 产品中文名称
     */
    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    /**
     * 产品英文名称
     */
    @ApiModelProperty(value = "产品英文名称")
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
     * 产品中文型号
     */
    @ApiModelProperty(name = "产品中文型号")
    private String pdCnModel;

    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    private String pdEnModel;

    /**
     * 计量单位中文名称
     */
    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    /**
     * 计量单位英文名称
     */
    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    /**
     * 单位符号
     */
    @ApiModelProperty("单位符号")
    private String meterUnitSymbol;
    /**
     * 品牌ID
     */
    @ApiModelProperty("品牌ID")
    private Long brandId;

    /**
     * 品牌中文名称
     */
    @ApiModelProperty("品牌中文名称")
    private String brandNameCn;

    /**
     * 品牌英文名称
     */
    @ApiModelProperty("品牌英文名称")
    private String brandNameEn;

    /**
     * 原产国家
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "原产国家")
    private Long countryId;

    /**
     * 原产地 手动输入
     */
    @ApiModelProperty(value = "原产地，手动输入")
    private String placeOrigin;

    /**
     * 保质期类型 -计量单位
     */
    @ApiModelProperty(value = "保质期类型，-计量单位")
    private String sellDateUnit;

    /**
     * 保质期
     */
    @ApiModelProperty(value = "保质期")
    private Integer sellByDate;

    /**
     * 备注
     */
    @ApiModelProperty(value = "产品备注")
    private String pdRemark;

    /**
     * 备注
     */
    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    /**
     * 产品主图缩略图 该字段快照不保存，实时查询
     */
    @ApiModelProperty(value = "产品主图缩略图")
    @TableField(exist = false)
    private String pdMainPath;

    @ApiModelProperty(value = "产品sku快照信息")
    @TableField(exist = false)
    private List<BizProductSkuSnapshot> skuSnapshotList;

}
