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
import java.math.BigDecimal;

/**
 * 扫码购物车表
 *
 * @author erp
 * @since 2024-03-09
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "pd_shopping_cart")
@ApiModel(value = "PdShoppingCart对象", description = "扫码购物车表")
public class PdShoppingCart extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID
     */
    @ApiModelProperty(value = "用户ID")
    private Long userId;

    /**
     * 产品ID（SPU ID）
     */
    @ApiModelProperty(value = "产品ID（SPU ID）")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * SKU编码（扫码获取）
     */
    @ApiModelProperty(value = "SKU编码（扫码获取）")
    private String skuCode;

    /**
     * 备注信息（最多 300 字）
     */
    @ApiModelProperty(value = "备注信息（最多 300 字）")
    private String remark;

    /**
     * 是否有备注：0-无，1-有
     */
    @ApiModelProperty(value = "是否有备注：0-无，1-有")
    private Integer hasRemark;

    /**
     * 购买数量
     */
    @ApiModelProperty(value = "购买数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal quantity;

    /**
     * 排序号（用于排序）
     */
    @ApiModelProperty(value = "排序号（用于排序）")
    private Integer sortOrder;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "逻辑删除标志")
    private Integer deleteFlag;
}
