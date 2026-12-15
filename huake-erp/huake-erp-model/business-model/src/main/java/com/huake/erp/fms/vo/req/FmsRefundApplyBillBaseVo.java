package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.wms.entity.WmsOrderRemark;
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
 * 退款申请单基础信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-28
 */
@Getter
@Setter
@ToString
@ApiModel("退款申请单基础信息实体类（cu）")
public class FmsRefundApplyBillBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6103553415052812926L;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("退款状态")
    private Integer refundStatus;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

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
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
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

    @ApiModelProperty("提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty("新增关联订单集合")
    private List<FmsApplyBillRelationOrder> addRelationOrders;

    @ApiModelProperty("删除关联订单集合")
    private List<Long> delRelationOrders;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
