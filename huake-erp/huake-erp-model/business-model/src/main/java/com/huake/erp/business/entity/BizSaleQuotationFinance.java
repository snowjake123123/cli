package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 出口订单财务信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode
@TableName("biz_sale_quotation_finance")
@ApiModel(value = "BizSaleQuotationFinance对象", description = "报价单财务信息")
public class BizSaleQuotationFinance implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long orderId;

    /**
     * 是否含税 0 否 1 是
     */
    @ApiModelProperty(value = "是否含税 0 否 1 是")
    @TableField(value = "is_tax")
    private Boolean tax;

    /**
     * 收款指定日期
     */
    @ApiModelProperty(value = "收款指定日期 格式yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date specifiedDate;

    /**
     * 账期收款天数
     */
    @ApiModelProperty(value = "账期收款天数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer accountCollectionDay;

    /**
     * 收款账户id
     */
    @ApiModelProperty(value = "收款账户id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizSaleQuotationFinance.collectionAccountId}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long collectionAccountId;

    /**
     * 收款账户名称
     */
    @ApiModelProperty(value = "收款账户名称")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizSaleQuotationFinance.collectionAccountName}")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @Size(max = 64, message = "{Size.BizSaleQuotationFinance.collectionAccountName}")
    private String collectionAccountName;

    /**
     * 账户名称
     */
    @ApiModelProperty(value = "账户名称")
    @Size(max = 64, message = "{Size.BizSaleQuotationFinance.accountName}")
    private String accountName;

    /**
     * 银行名称
     */
    @ApiModelProperty(value = "银行名称")
    @Size(max = 100, message = "{Size.BizSaleQuotationFinance.bankName}")
    private String bankName;

    /**
     * 银行账户
     */
    @ApiModelProperty(value = "银行账户")
    @Size(max = 64, message = "{Size.BizSaleQuotationFinance.bankAccount}")
    private String bankAccount;

    /**
     * swift账号
     */
    @ApiModelProperty(value = "swift码")
    private String swiftAccount;

    /**
     * 开户行
     */
    @TableField("bank_of_deposit")
    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    /**
     * 银行地址
     */
    @ApiModelProperty(value = "银行地址")
    @Size(max = 500, message = "{Size.BizSaleQuotationFinance.bankAddress}")
    private String bankAddress;

    /**
     * 租户Id
     */
    @ApiModelProperty(value = "租户Id")
    private Long tenantId;


}
