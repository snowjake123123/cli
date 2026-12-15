package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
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
import java.util.List;

/**
 * 付款单列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-30
 */
@Getter
@Setter
@ToString
@ApiModel("付款单列表响应实体类")
public class FmsPaymentBillPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2465230115980434993L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态;1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("申请人")
    private String applicant;

    @ApiModelProperty("付款总额")
    private BigDecimal payableAmount;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("实付总额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty("币别名称")
    private String actuallyCurrencyName;

    @ApiModelProperty("付款账户")
    private String paymentAccountName;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @TableField("settlement_mode_id")
    @ApiModelProperty("结算方式id")
    private Long settlementModeId;

    @ApiModelProperty("结算方式")
    private String settlementMode;

    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @ApiModelProperty("源单编号，多个以逗号分隔")
    private String sourceBillId;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("创建人姓名（制单人）")
    private String createName;
    private Long createBy;

    @ApiModelProperty("源单集合")
    private List<FmsPaymentRelationBillRespVo> relationBillRespVos;

    @ApiModelProperty("合并后母单id")
    private Long masterOrderId;

    @ApiModelProperty("是否合并单")
    private Boolean isSubBill = Boolean.FALSE;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
    /**
     * 是否红单
     */
    @ApiModelProperty(value = "是否红单 0 否 1 是")
    private Boolean isRedBill = Boolean.FALSE;

    @ApiModelProperty("是否已被红冲")
    @TableField("is_redReverse")
    private Boolean isRedReverse = Boolean.FALSE;

    @ApiModelProperty("是否是异常单据")
    @TableField("is_abnormal")
    private Boolean isAbnormal = Boolean.FALSE;
}
