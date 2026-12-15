package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 付款申请单信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-27
 */
@Getter
@Setter
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
@ApiModel("付款申请单信息实体类（cu）")
public class FmsPaymentApplyBillVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6231219525213579465L;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("部门id")
    @NotNull(message = "{NotNull.FmsPaymentApplyBillVo.deptId}")
    private Long deptId;

    @ApiModelProperty("部门名称")
    @NotBlank(message = "{NotBlank.FmsPaymentApplyBillVo.deptName}")
    private String deptName;

    @ApiModelProperty("申请总额")
    private BigDecimal totalAmount;

    @ApiModelProperty("币别id")
    @NotNull(message = "{NotNull.FmsPaymentApplyBillVo.currencyId}")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    @NotBlank(message = "{NotBlank.FmsPaymentApplyBillVo.currencyName}")
    private String currencyName;

    @ApiModelProperty("期望付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectDate;

    @ApiModelProperty("银行账户id（收款账户）")
    private Long accountId;

    @ApiModelProperty("银行账户名称（收款账户）")
    @NotBlank(message = "{NotBlank.FmsPaymentApplyBillVo.accountName}")
    private String accountName;

    @ApiModelProperty("银行账户卡号（收款账号）")
    @NotBlank(message = "{NotBlank.FmsPaymentApplyBillVo.bankAccount}")
    private String bankAccount;

    @ApiModelProperty("开户行")
    @NotBlank(message = "{NotBlank.FmsPaymentApplyBillVo.bankOfDeposit}")
    private String bankOfDeposit;

    @ApiModelProperty("来源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty("备注（付款事由）")
    private String remark;

    @ApiModelProperty("是否保存付款信息")
    private Boolean savePaymentInfo;

    @ApiModelProperty("是否重复")
    private Boolean repeatOrNot;

    @ApiModelProperty("付款申请单关联订单信息集合")
    @Valid
    @NotEmpty(groups = InsertGroup.class, message = "{NotEmpty.FmsPaymentApplyBillVo.relationBillList}")
    private List<FmsApplyBillRelationOrder> relationBillList;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

}
