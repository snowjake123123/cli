package com.huake.erp.fms.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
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
 * 生成付款申请单信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-25
 */
@Getter
@Setter
@ToString
@ApiModel("生成付款申请单信息实体类")
public class FmsGeneratePaymentApplyBillVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3940360514794409227L;

    @ApiModelProperty("付款申请单id;主键id")
    private Long billId;

    @ApiModelProperty("付款申请单编号")
    private String code;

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

    @ApiModelProperty("申请总额")
    private BigDecimal totalAmount;

    @TableField("expect_date")
    @ApiModelProperty("期望付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectDate;

    /**
     * see:FmsPabSourceOrderTypeEnum
     */
    @ApiModelProperty("源单类型;3：采购订单，24：物流结算单")
    private Integer sourceBillType;

    @ApiModelProperty("是否含税")
    private Boolean tax;

    @ApiModelProperty("付款申请单关联订单信息集合")
    private List<FmsApplyBillRelationOrder> relationBillList;
}
