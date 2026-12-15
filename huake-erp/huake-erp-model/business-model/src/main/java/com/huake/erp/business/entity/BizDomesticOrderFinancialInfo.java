package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 内销订单财务信息实体类
 *
 * @author jiangzc
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("内销订单财务信息实体类")
@TableName("biz_domestic_order_financial_info")
public class BizDomesticOrderFinancialInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8583203042253337977L;

    @TableId(value = "financial_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "主键id")
    private Long financialId;
    /**
     * 订单id
     */
    @ApiModelProperty(name = "订单id")
    private Long orderId;
    /**
     * 是否开票;0否 1 是
     */
    @ApiModelProperty(name = "是否开票", notes = "0否 1 是")
    private Boolean isInvoice;
    /**
     * 是否含税;0否 1 是
     */
    @ApiModelProperty(name = "是否含税", notes = "0否 1 是")
    private Boolean isTax;

    /**
     * 收款指定日期
     */
    @ApiModelProperty(value = "收款指定日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date specifiedDate;

    /**
     * 账期收款天数
     */
    @ApiModelProperty(value = "账期收款天数")
    private Integer accountCollectionDay;
    /**
     * 收款账户id
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(name = "收款账户id")
    private Long collectionAccountId;
    /**
     * 收款账户名称
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty(name = "收款账户名称")
    private String collectionAccountName;
    /**
     * 账户名称
     */
    @ApiModelProperty(name = "账户名称")
    private String accountName;
    /**
     * 银行名称
     */
    @ApiModelProperty(name = "银行名称")
    private String bankName;
    /**
     * 银行账户
     */
    @ApiModelProperty(name = "银行账户")
    private String bankAccount;
    /**
     * 银行地址
     */
    @ApiModelProperty(name = "银行地址")
    private String bankAddress;
    /**
     * 开户行
     */
    @TableField("bank_of_deposit")
    private String bankOfDeposit;
    /**
     * 租户号
     */
    @ApiModelProperty(name = "租户号")
    private Long tenantId;
}
