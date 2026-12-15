package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 产品库存设置信息表
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Getter
@Setter
@TableName(value = "pd_info_inventory")
@ApiModel(value = "PdInfoInventory对象", description = "产品库存设置信息表")
public class PdInfoInventory implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    /**
     * 默认仓库id
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(value = "默认仓库，id")
    private Long warehouseId;

    /**
     * 最大库存
     */
    @ApiModelProperty(value = "最大库存")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer maxInventory;

    /**
     * 最小库存
     */
    @ApiModelProperty(value = "最小库存")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer minInventory;

    /**
     * 入库检验方式 0 全检 1 抽检 2 免检
     */
    @ApiModelProperty(value = "入库检验方式 0 全检 1 抽检 2 免检")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer inWarehouseType;

    /**
     * 入库抽检比例
     */
    @ApiModelProperty(value = "入库抽检比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal inWarehouseProportion;

    /**
     * 出库检验方式
     */
    @ApiModelProperty(value = "出库检验方式 0 全检 1 抽检 2 免检 3 在库天数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer outWarehouseType;

    /**
     * 出库抽检比例
     */
    @ApiModelProperty(value = "出库抽检比例")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal outWarehouseProportion;

    /**
     * 在库天数
     */
    @ApiModelProperty(value = "在库天数")
    private Integer outWarehouseDay;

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

    @ApiModelProperty(value = "是否启用效期管理: 0 否 1 是")
    private Integer expiryEnabled;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}
