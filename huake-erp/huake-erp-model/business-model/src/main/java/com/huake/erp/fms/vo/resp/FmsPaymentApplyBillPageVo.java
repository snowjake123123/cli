package com.huake.erp.fms.vo.resp;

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
 * 付款申请单列表查询响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-27
 */
@Getter
@Setter
@ToString
@ApiModel("付款申请单列表查询响应实体类")
public class FmsPaymentApplyBillPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1336628769253912713L;

    @ApiModelProperty("付款申请单id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态 1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("申请总额")
    private BigDecimal totalAmount;

    @ApiModelProperty("期望付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectDate;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("付款状态（仅在列表展示）")
    private Integer paymentStatus;

    @ApiModelProperty("创建人（申请人）")
    private String createName;

    @ApiModelProperty("付款账户")
    private String paymentAccountName;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("实付总额")
    private BigDecimal totalActualPayment;

    @ApiModelProperty("实际付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentTime;
}
