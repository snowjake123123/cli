package com.huake.erp.business.vo.resp;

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
 * 销售记录列表响应
 *
 * @author kimi
 * @since 2023-04-11
 **/
@Setter
@Getter
@ToString
@ApiModel(description = "销售记录列表响应", value = "BizSalePageVo")
public class BizSalePageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5631260131978803453L;

    /**
     * 单据主键 id（内销 order_id / 出口 id / 电商 order_id）
     */
    @ApiModelProperty(name = "主键id")
    private Long orderId;

    /**
     * 单据日期，格式 yyyy-MM-dd
     */
    @ApiModelProperty(name = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    /**
     * 单据编号
     */
    @ApiModelProperty(name = "单据编号")
    private String orderCode;

    /**
     * 单据状态，取值见枚举 BizOrderStatusEnum
     */
    @ApiModelProperty(name = "单据状态", notes = "状态 请查看枚举 BizOrderStatusEnum")
    private Integer orderStatus;

    /**
     * 单据类型：12 内销 13 出口 135 跨境 136 在线
     */
    @ApiModelProperty(name = "订单类型 12内销 13出口 135跨境 136在线", notes = "12内销 13出口 135跨境 136在线")
    private Integer orderType;

    /**
     * 审核状态：-1 未提交，0 审核中，1 审核通过，2 审核驳回，3 异常关闭
     */
    @ApiModelProperty(name = "审核状态", notes = "-1 未提交，0-审核中，1-审核通过，2-审核驳回，3-异常关闭")
    private Integer flowState;

    /**
     * 制单人名称
     */
    @ApiModelProperty(name = "制单人名称")
    private String preparedName;

    /**
     * 订单金额（原币）
     */
    @ApiModelProperty(name = "订单金额")
    private BigDecimal totalOrderAmount;

    /**
     * 本位币金额
     */
    @ApiModelProperty("本位币金额")
    private BigDecimal baseCurrencyAmount;

    /**
     * 币别名称
     */
    @ApiModelProperty(name = "币别")
    private String currency;

    /**
     * 交货日期，格式 yyyy-MM-dd；电商订单仅交期类型为指定日期时有值
     */
    @ApiModelProperty(name = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    /**
     * 交货日期类型，仅电商订单（135跨境/136在线）返回，内销/出口恒为 null：0 指定日期 1 预付款到账 2 尾款到账
     */
    @ApiModelProperty(name = "交货日期类型", notes = "仅电商订单返回：0指定日期 1预付款到账 2尾款到账")
    private Integer deliveryDateType;

    /**
     * 交货天数，仅电商订单且交货日期类型非 0 时返回（到账后 N 个自然日内），内销/出口恒为 null
     */
    @ApiModelProperty(name = "交货天数", notes = "交货日期类型非0时有效：到账后N个自然日内")
    private Integer deliveryDay;

    /**
     * 订单备注
     */
    @ApiModelProperty(name = "订单备注")
    private String remark;

    /**
     * 是否有开票记录（电商订单不涉及开票，恒为 false）
     */
    @ApiModelProperty(name = "是否有开票记录")
    private Boolean hasInvoiceRecord = false;

    /**
     * 是否有收款记录
     */
    @ApiModelProperty(name = "是否有收款记录")
    private Boolean hasCollectionRecord = false;

    /**
     * 是否有单证记录（电商订单不涉及单证，恒为 false）
     */
    @ApiModelProperty(name = "是否有单证记录")
    private Boolean hasDocumentsRecord = false;

}
