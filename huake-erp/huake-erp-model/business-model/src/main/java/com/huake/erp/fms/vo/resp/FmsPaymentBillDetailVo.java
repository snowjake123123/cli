package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * 付款单详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-30
 */
@Getter
@Setter
@ToString
@ApiModel("付款单详情响应实体类")
public class FmsPaymentBillDetailVo extends PrintModel implements Serializable {
    @Serial
    private static final long serialVersionUID = 3594195647306246067L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentTime;

    @ApiModelProperty("单据状态;1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer billStatus;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("申请人")
    private String applicant;

    @ApiModelProperty("付款总额")
    private BigDecimal payableAmount;


    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("实付总额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty("实付金额币别id")
    private Long actuallyCurrencyId;

    @ApiModelProperty("币别名称")
    private String actuallyCurrencyName;

    @ApiModelProperty("银行账户id（收款账户）")
    private Long accountId;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @ApiModelProperty("结算方式")
    private String settlementMode;
    /**
     * 结算方式id
     */
    @ApiModelProperty(name = "结算方式id")
    private Long settlementModeId;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @ApiModelProperty("付款账户id")
    private String paymentAccountId;

    @ApiModelProperty("付款账户")
    private String paymentAccountName;

    @ApiModelProperty("付款银行")
    private String paymentBank;

    @ApiModelProperty("付款账号")
    private String paymentAccountNumber;

    @ApiModelProperty("源单编号，多个以逗号分隔")
    private String sourceBillId;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("备注（付款事由）")
    private String remark;

    @ApiModelProperty("创建人姓名（制单人）")
    private String createName;

    @ApiModelProperty("关联订单集合")
    private List<FmsPaymentRelationBill> relationBillList;

    @ApiModelProperty("附件信息集合")
    private List<BizFileResp> bizFileRespList;

    @ApiModelProperty("是否合并后子单")
    private Boolean isSubBill = Boolean.FALSE;

    @ApiModelProperty("是否合并后母单")
    private Boolean isMergeBill = Boolean.FALSE;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("冲红源单id")
    private Long redSourceBillId;

    @ApiModelProperty("冲红源单编号")
    private String redSourceBillCode;

    @ApiModelProperty("是否红单")
    private Boolean isRedBill = Boolean.FALSE;

    @ApiModelProperty("是否已被红冲")
    @TableField("is_redReverse")
    private Boolean isRedReverse = Boolean.FALSE;

    @ApiModelProperty("是否是异常单据")
    @TableField("is_abnormal")
    private Boolean isAbnormal = Boolean.FALSE;

    @ApiModelProperty("子单集合")
    private List<FmsPaymentBillPageVo> subList;
    @TableField("submit_date")
    @ApiModelProperty("提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;
}
