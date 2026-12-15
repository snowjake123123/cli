package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 内销订单交易信息实体类
 *
 * @author jiangzc
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("内销订单交易信息实体类")
@TableName("biz_domestic_order_trade")
public class BizDomesticOrderTrade implements Serializable {

    @Serial
    private static final long serialVersionUID = -2836491018514546071L;

    /**
     * 主键id
     */
    @TableId(value = "trade_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "主键id")
    private Long tradeId;
    /**
     * 订单id
     */
    @ApiModelProperty(name = "订单id")
    private Long orderId;
    /**
     * 订单条款id
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(name = "订单条款id")
    private Long clauseId;
    /**
     * 订单条款名称
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(name = "订单条款名称")
    private String clauseName;
    /**
     * 交货日期类型;0:指定日期 1:预付款到帐 2:尾款到账
     */
    @ApiModelProperty(name = "交货日期类型", notes = "0:指定日期 1:预付款到帐 2:尾款到账")
    private Integer deliveryDateType;
    /**
     * 交货日期;指定日期有此参数
     */
    @ApiModelProperty(name = "交货日期", notes = "指定日期有此参数")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date deliveryDate;
    /**
     * 天数;预付款、尾账到款 有此参数
     */
    @ApiModelProperty(name = "天数", notes = "预付款、尾账到款 有此参数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer day;
    /**
     * 条款内容
     */
    @ApiModelProperty(name = "条款内容")
    private String clauseContent;
    /**
     * 补充条款内容
     */
    @ApiModelProperty(name = "补充条款内容")
    private String replenishClauseContent;
    /**
     * 租户id
     */
    @ApiModelProperty(name = "租户id")
    private Long tenantId;
}
