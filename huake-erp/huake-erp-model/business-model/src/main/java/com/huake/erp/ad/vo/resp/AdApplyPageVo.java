package com.huake.erp.ad.vo.resp;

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
 * 广告申请列表响应VO
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString
@ApiModel("广告申请列表响应")
public class AdApplyPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("申请编号")
    private String applyNo;

    @ApiModelProperty("计划名称")
    private String planName;

    @ApiModelProperty("渠道ID")
    private Long channelId;

    @ApiModelProperty("渠道名称")
    private String channelName;

    @ApiModelProperty("渠道图标")
    private String channelIcon;

    @ApiModelProperty("品牌或产品名称")
    private String brandProduct;

    @ApiModelProperty("店铺账号")
    private String shopAccountId;

    @ApiModelProperty("店铺名称（关联渠道店铺配置）")
    private String shopName;

    @ApiModelProperty("申请人ID")
    private Long applicantId;

    @ApiModelProperty("申请人姓名")
    private String applicantName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("申请日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyDate;

    @ApiModelProperty("费用总计（本位币）")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("费用总计（原币，用户录入金额）")
    private BigDecimal totalBudget;

    @ApiModelProperty("币种")
    private String currency;

    @ApiModelProperty("服务商")
    private String serviceProvider;

    @ApiModelProperty("状态：0-草稿，1-待审批，2-审批通过，3-已驳回，4-执行中，5-已完成")
    private Integer status;

    @ApiModelProperty("状态描述")
    private String statusDesc;

    @ApiModelProperty("审批流程模型ID")
    private Long instanceId;

    @ApiModelProperty("流程状态：4-未提交，0-审批中，1-审核通过，2-审批驳回")
    private Integer flowStatus;

    @ApiModelProperty("流程状态描述")
    private String flowStatusDesc;

    @ApiModelProperty("主流投放渠道标签文本")
    private String mainChannelTag;

    @ApiModelProperty("申请付款总额（关联付款申请单金额，本位币）")
    private BigDecimal paidAmount;

    @ApiModelProperty("付款申请单号（关联 FMS 付款申请单，未生成时为空）")
    private String paymentNo;
}
