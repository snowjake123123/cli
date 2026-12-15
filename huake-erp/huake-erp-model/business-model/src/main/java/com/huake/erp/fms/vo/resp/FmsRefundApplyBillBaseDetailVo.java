package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 退款申请单查询详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-29
 */
@Getter
@Setter
@ToString
@ApiModel("退款申请单查询详情响应实体类")
public class FmsRefundApplyBillBaseDetailVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4018325495796158812L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("申请部门id")
    private Long deptId;

    @ApiModelProperty("申请部门名称")
    private String deptName;

    @ApiModelProperty("退款总额")
    private BigDecimal refundAmount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("银行账户id（收款账户）")
    private Long accountId;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @ApiModelProperty("退款事由")
    private String remark;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名（申请人）")
    private String createName;

    @ApiModelProperty("关联订单集合")
    private List<FmsApplyBillRelationOrder> relationOrders;

}
