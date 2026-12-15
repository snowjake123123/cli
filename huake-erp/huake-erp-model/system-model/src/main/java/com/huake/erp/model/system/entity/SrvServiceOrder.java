package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 服务订单实体（单头），管理端销售人员创建的增值服务订单：一张订单对应一个租户、
 * 一个或多个服务商品（明细见 sys_service_order_item，订单类型在明细行按行定义），
 * 提交时逐行执行资源联动（版本套餐本期仅记录不联动）。金额合计、付款与状态为整单语义。
 * 不参与逻辑删除（草稿物理删，见 SrvOrderBaseModel 说明）。
 *
 * @author 杨海生
 * @since 2026-09-04
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_service_order")
@ApiModel(value = "SrvServiceOrder", description = "服务订单表(单头)")
public class SrvServiceOrder extends SrvOrderBaseModel {

    /**
     * 订单ID（雪花主键）
     */
    @ApiModelProperty("订单ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long orderId;

    /**
     * 订单编号，格式 FW-yyyyMMdd-序号，保存草稿时经编码规则服务生成，提交后不可变更
     */
    @ApiModelProperty("订单编号")
    private String orderNo;

    /**
     * 目标租户ID（下单时快照归属，管理端手动指定，非登录人租户）
     */
    @ApiModelProperty("目标租户ID")
    private Long tenantId;

    /**
     * 租户编号快照（防租户编号变更影响历史单展示）
     */
    @ApiModelProperty("租户编号快照")
    private String tenantCode;

    /**
     * 租户名称快照
     */
    @ApiModelProperty("租户名称快照")
    private String tenantName;

    /**
     * 创建人ID（管理端下单用户）
     */
    @ApiModelProperty("创建人ID")
    private Long createUserId;

    /**
     * 创建人姓名快照（当前登录人自动带出，只读）
     */
    @ApiModelProperty("创建人姓名快照")
    private String createUserName;

    /**
     * 单据日期（业务录入日期，默认当日，与提交完成时间分开保存）
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    /**
     * 订单原价 = 各明细行小计之和，服务端计算不信任前端
     */
    @ApiModelProperty("订单原价(元)")
    private BigDecimal originalAmount;

    /**
     * 实付金额（整单一笔，人工录入，允许与原价不一致，如协议折扣）
     */
    @ApiModelProperty("实付金额(元)")
    private BigDecimal actualAmount;

    /**
     * 付款方式:1对公转账 2微信支付 3支付宝 0无
     */
    @ApiModelProperty("付款方式:1对公转账 2微信支付 3支付宝 0无")
    private Integer payMethod;

    /**
     * 订单状态:0未完成 1已完成（终态，不可修改删除）
     */
    @ApiModelProperty("订单状态:0未完成 1已完成")
    private Integer orderStatus;

    /**
     * 付款状态:0未付款 1已付款（确认收款不可逆；实付为0或付款方式为无的单提交时直接置为已付款）
     */
    @ApiModelProperty("付款状态:0未付款 1已付款")
    private Integer payStatus;

    /**
     * 提交完成时间（即业务端展示的开通时间，未完成为 null）
     */
    @ApiModelProperty("提交完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date submitTime;

    /**
     * 备注（对客户可见：合同号/折扣协议/纠错原订单号）
     */
    @ApiModelProperty("备注")
    private String remark;
}
