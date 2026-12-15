package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 业务端"我的订单-已购服务"列表行（按明细行展示：一行=一个商品，同单号可多行；
 * 仅本租户已完成订单，字段按 PRD 第七章口径收敛，不含付款状态与操作列）。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Setter
@Getter
@ToString
@ApiModel(value = "SrvMyOrderPageVo", description = "我的订单-已购服务列表行")
public class SrvMyOrderPageVo {

    /**
     * 明细行ID
     */
    @ApiModelProperty("明细行ID")
    private Long itemId;

    /**
     * 订单ID（同单多行相同，前端可按此分组）
     */
    @ApiModelProperty("订单ID")
    private Long orderId;

    /**
     * 订单编号（同单多行相同）
     */
    @ApiModelProperty("订单编号")
    private String orderNo;

    /**
     * 服务类型:1版本套餐 2功能模块 3资源增购
     */
    @ApiModelProperty("服务类型:1版本套餐 2功能模块 3资源增购")
    private Integer serviceType;

    /**
     * 商品名称（下单时快照）
     */
    @ApiModelProperty("商品名称")
    private String productName;

    /**
     * 数量
     */
    @ApiModelProperty("数量")
    private Integer quantity;

    /**
     * 支付方式:1对公转账 2微信支付 3支付宝 0无
     */
    @ApiModelProperty("支付方式")
    private Integer payMethod;

    /**
     * 单价（下单时快照）
     */
    @ApiModelProperty("单价(元)")
    private BigDecimal unitPrice;

    /**
     * 行小计 = 数量 × 单价（下单时快照，不随后续调价变化）
     */
    @ApiModelProperty("行小计(元)")
    private BigDecimal lineAmount;

    /**
     * 单据日期（格式 yyyy-MM-dd，下单时录入；字段名与展示口径同管理端 /page）
     */
    @ApiModelProperty("单据日期(yyyy-MM-dd)")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    /**
     * 订单原价 = 各明细行小计之和（同单多行相同，服务端计算快照，不随后续调价变化）
     */
    @ApiModelProperty("订单原价(元)")
    private BigDecimal originalAmount;

    /**
     * 实付金额（同单多行相同，下单时录入快照，允许与订单原价不一致=折扣；字段名与口径同管理端）
     */
    @ApiModelProperty("实付金额(元)")
    private BigDecimal actualAmount;

    /**
     * 订单完成时间（提交时间，含时分秒；区别于单据日期 billDate）
     */
    @ApiModelProperty("订单完成时间(yyyy-MM-dd HH:mm:ss)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date submitTime;

    /**
     * 备注（对客户可见，空值前端展示为"—"）
     */
    @ApiModelProperty("备注")
    private String remark;
}
