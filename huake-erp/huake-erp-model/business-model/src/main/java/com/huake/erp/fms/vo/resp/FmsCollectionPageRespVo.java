package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 收款单列表返回数据
 *
 * @author heyangyang
 * @since 2023-06-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsCollectionPageRespVo", description = "收款单列表数据返回")
public class FmsCollectionPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7960330439321718745L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    private Long orderId;

    /**
     * 单据状态 0未完成1未认领2已认领3已完成
     */
    @ApiModelProperty("单据状态 1未完成 4已完成")
    private Integer orderStatus;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;
    
    @ApiModelProperty("审核状态")
    private Integer flowState;
    
    @ApiModelProperty("流程id")
    private Long instanceId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;
    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    private String createName;
    /**
     * 到账日期
     */
    @ApiModelProperty("到账日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;
    /**
     * 到账金额
     */
    @ApiModelProperty("到账金额")
    private BigDecimal arrivalAmount;

    /**
     * 到账币别名称
     */
    @ApiModelProperty("到账币别名称")
    private String currencyName;

    /**
     * 手续费
     */
    @ApiModelProperty(value = "手续费")
    @TableField("trouble_charge")
    private BigDecimal troubleCharge;

    /**
     * 实收金额
     */
    @ApiModelProperty(value = "实收金额")
    private BigDecimal realIncomeAmount;

    /**
     * 本位币别
     */
    @ApiModelProperty("本位币别名称")
    private String standardCurrencyName;

    /**
     * 收款账户
     */
    @ApiModelProperty("收款账户")
    private String accountName;
    /**
     * 收款账号
     */
    @ApiModelProperty("收款账号")
    private String receiptAccountNo;

    /**
     * 是否红单
     */
    @ApiModelProperty(value = "是否红单")
    private Boolean isRedBill;

    /**
     * 付款备注
     */
    @ApiModelProperty("付款备注")
    private String paymentRemarks;

    @ApiModelProperty("创建人")
    private Long createBy;
    
    @ApiModelProperty("是否异常单据")
    private Boolean isAbnormal = Boolean.FALSE;
}
