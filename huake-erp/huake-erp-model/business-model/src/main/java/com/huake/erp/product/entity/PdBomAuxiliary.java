package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * bom 辅料表
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pd_bom_auxiliary")
@ApiModel(value = "PdBomAuxiliary对象", description = "bom 辅料表")
public class PdBomAuxiliary implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * bom产品id
     */
    @ApiModelProperty(value = "bom产品id")
    @TableId(value = "auxiliary_id", type = IdType.ASSIGN_ID)
    private Long auxiliaryId;

    /**
     * bom主键id
     */
    @ApiModelProperty(value = "bom主键id")
    @TableField("bom_id")
    private Long bomId;

    /**
     * spu id
     */
    @ApiModelProperty(value = "spu id")
    @TableField("pd_id")
    private Long pdId;

    /**
     * sku id
     */
    @ApiModelProperty(value = "sku id")
    @TableField("sku_pd_id")
    private Long skuPdId;

    /**
     * 用量信息
     */
    @ApiModelProperty(value = "用量信息")
    @TableField("`usage`")
    @NotNull(message = "{NotNull.PdBomAuxiliary.usage}")
    private BigDecimal usage;

    /**
     * 损耗率
     */
    @ApiModelProperty(value = "损耗率")
    @TableField("loss_rate")
    private BigDecimal lossRate;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @TableField("remarks")
    private String remarks;

    /**
     * 创建者
     */
    @ApiModelProperty(value = "创建者")
    @TableField("create_by")
    private Long createBy;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private Date createTime;

}
