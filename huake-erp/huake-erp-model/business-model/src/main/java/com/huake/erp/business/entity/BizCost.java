package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 费用信息关联表(BizCost)实体类
 *
 * @author sunxk
 * @since 2023-05-04
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "biz_cost")
@ApiModel(value = "BizCost", description = "费用信息关联表")
public class BizCost extends BaseModel {

    @Serial
    private static final long serialVersionUID = -87494283414368707L;


    @ApiModelProperty("费用id主键")
    @TableId
    private Long id;

    @ApiModelProperty("基础资料费用id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long costId;

    @ApiModelProperty("基础资料费用中文名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String costName;

    @ApiModelProperty("基础资料费用中文名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String costEnName;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据类型 枚举类维护")
    private Integer billType;

    @ApiModelProperty("付费方式id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long paymentMethodId;

    @ApiModelProperty("付费方式名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String paymentMethodName;

    @ApiModelProperty("币别id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long currencyId;

    @ApiModelProperty("币别名称")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String currencyName;

    @ApiModelProperty("币别符号")
    @TableField(exist = false)
    private String currencySymbol;

    @ApiModelProperty("收款单位")
    private String collectionUnit;

    @ApiModelProperty("费用金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal costAmount;

    @ApiModelProperty("是否开票")
    @TableField(value = "is_invoiced")
    private Boolean invoiced;
    /**
     * 本位币费用金额
     */
    @TableField(value = "base_currency_cost_amount", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("本位币费用金额")
    private BigDecimal baseCurrencyCostAmount;

    @ApiModelProperty("备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remarks;

    @TableField(exist = false)
    private Integer deleteFlag;

    @TableField(exist = false)
    private Long updateBy;

    @TableField(exist = false)
    private Date updateTime;

}
