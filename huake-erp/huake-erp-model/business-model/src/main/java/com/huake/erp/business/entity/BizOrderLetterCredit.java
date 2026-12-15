package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售订单信用证信息
 *
 * @author heyangyang
 * @since 2023-12-15
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = false)
@TableName("biz_order_letter_credit")
@ApiModel(value = "BizOrderLetterCredit对象", description = "销售订单信用证信息")
public class BizOrderLetterCredit implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单译文信息
     */
    @ApiModelProperty(value = "订单译文信息")
    @TableId(value = "letter_credit_id", type = IdType.ASSIGN_ID)
    private Long letterCreditId;

    /**
     * 订单id信息
     */
    @ApiModelProperty(value = "订单id信息")
    private Long orderId;

    /**
     * 信用证号
     */
    @ApiModelProperty(value = "信用证号")
    private String creditCode;

    /**
     * 开证日期
     */
    @ApiModelProperty(value = "开证日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date creditDate;

    /**
     * 信用证有效期
     */
    @ApiModelProperty(value = "信用证有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date validityCreditDate;

    /**
     * 信用证金额
     */
    @ApiModelProperty(value = "信用证金额")
    private BigDecimal creditAmount;

    /**
     * 交单期限
     */
    @ApiModelProperty(value = "交单期限")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Integer collectionPeriod;

    /**
     * 期限描述
     */
    @ApiModelProperty(value = "期限描述")
    private String termDescription;

    /**
     * 租户Id
     */
    @ApiModelProperty(value = "租户Id")
    private Long tenantId;


}
