package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 生成付款单信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("生成付款单信息实体类")
public class FmsGeneratePaymentBillVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6654876468840617157L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("部门id;多个以‘,’分隔")
    private String deptId;

    @ApiModelProperty("部门名称;多个以‘,’分隔")
    private String deptName;

    @ApiModelProperty("申请人;多个以‘,’分隔")
    private String applicant;

    @ApiModelProperty("应付金额")
    private BigDecimal payableAmount;

    @ApiModelProperty("实付金额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("银行账户id（收款账户）")
    private Long accountId;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @ApiModelProperty("源单id，多个以逗号分隔")
    private String sourceBillId;

    @ApiModelProperty("源单id")
    private Long sourceId;

    @ApiModelProperty("源单编号，多个以逗号分隔")
    private String sourceBillCode;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("备注（付款事由）")
    private String remark;

    @ApiModelProperty("关联订单")
    private FmsPaymentRelationBill relationBill;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}
