package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
import java.util.List;

/**
 * 付款申请单详情响应类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("付款申请单详情响应类")
public class FmsPaymentApplyBillDetailVo extends PrintModel implements Serializable {
    @Serial
    private static final long serialVersionUID = -4163224762164749627L;

    @ApiModelProperty("付款申请单id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("申请总额")
    private BigDecimal totalAmount;

    @ApiModelProperty("本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("期望付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectDate;

    @ApiModelProperty("实际付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentTime;

    @ApiModelProperty("银行账户id（收款账户）")
    private Long accountId;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @ApiModelProperty("备注（付款事由）")
    private String remark;

    @ApiModelProperty("来源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty("创建人（申请人）")
    private String createName;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("是否保存付款信息")
    private Boolean savePaymentInfo;

    @ApiModelProperty("关联订单集合")
    private List<FmsApplyBillRelationOrder> relationBillList;

    @ApiModelProperty("附件信息集合(付款单)")
    private List<BizFileResp> bizFileRespList;

    @ApiModelProperty("审批人信息集合")
    private List<FmsPaymentApplyBillApproveVo> approveList;

    @ApiModelProperty("采购订单产品信息集合")
    private List<FmsApplyBillRelationProductVo> relationProductList;
}
