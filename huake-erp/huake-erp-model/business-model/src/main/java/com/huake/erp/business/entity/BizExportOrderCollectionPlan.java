package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 出口订单付款方式
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("biz_export_order_collection_plan")
@ApiModel(value = "BizExportOrderCollectionPlan对象", description = "出口订单收款计划")
public class BizExportOrderCollectionPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long exportOdId;

    /**
     * 结算方式id
     */
    @ApiModelProperty(value = "结算方式id")
    @TableField(value = "settlement_method_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long settlementMethodId;

    /**
     * 结算方式中文名称
     */
    @ApiModelProperty(value = "结算方式中文名称")
    @TableField(value = "settlement_method_cn_name", updateStrategy = FieldStrategy.ALWAYS)
    private String settlementMethodCnName;

    /**
     * 结算方式英文名字
     */
    @ApiModelProperty(value = "结算方式英文名字")
    @TableField(value = "settlement_method_en_name", updateStrategy = FieldStrategy.ALWAYS)
    private String settlementMethodEnName;

    /**
     * 支付属性id
     */
    @ApiModelProperty(value = "支付属性id")
    @TableField(value = "payment_attribute_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long paymentAttributeId;

    /**
     * 支付属性中文名字
     */
    @ApiModelProperty(value = "支付属性中文名字")
    @TableField(value = "payment_attribute_cn_name", updateStrategy = FieldStrategy.ALWAYS)
    private String paymentAttributeCnName;

    /**
     * 支付属性英文名字
     */
    @ApiModelProperty(value = "支付属性英文名字")
    @TableField(value = "payment_attribute_en_name", updateStrategy = FieldStrategy.ALWAYS)
    private String paymentAttributeEnName;

    /**
     * 收款日期
     */
    @ApiModelProperty(value = "收款日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date collectionTime;

    @ApiModelProperty(value = "自然日")
    private Integer naturalDayNum;

    /**
     * 比例 （存储百分数）
     */
    @ApiModelProperty(value = "比例 （存储百分数）")
    @BigDecimalCustomize(scale = 3)
    private BigDecimal proportion;

    /**
     * 金额
     */
    @ApiModelProperty(value = "金额")
    private BigDecimal amount;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    /**
     * 收款类型 0:首付款 1 中期款 2 尾款 3 全款
     */
    @ApiModelProperty(value = "收款类型 0:首付款 1 中期款 2 尾款  3 全款")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer collectionType;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;
}
