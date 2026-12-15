package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2023-03-06
 */

@Getter
@Setter
@ToString
@ApiModel("内销订单新增财务信息实体类")
public class BizDomesticOrderFinancialInfoAdd {

    @ApiModelProperty(value = "主键id")
    private Long financialId;

    @ApiModelProperty(value = "订单id")
    private Long orderId;


    @ApiModelProperty(value = "是否开票", notes = "0否 1 是")
    private Boolean isInvoice;
    /**
     * 是否含税;0否 1 是
     */
    @ApiModelProperty(value = "是否含税", notes = "0否 1 是")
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
    @ApiModelProperty(value = "收款账户id", notes = "调取系统设置的业务资料-银行账户")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizDomesticOrderFinancialInfoAdd.collectionAccountId}")
    private Long collectionAccountId;
    /**
     * 收款账户名称
     */
    @ApiModelProperty(value = "收款账户名称")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizDomesticOrderFinancialInfoAdd.collectionAccountName}")
    private String collectionAccountName;
    /**
     * 账户名称
     */
    @ApiModelProperty(value = "账户名称", notes = "根据收款账户自动获取")
    @Size(max = 64, message = "{Size.BizDomesticOrderFinancialInfoAdd.accountName}")
    private String accountName;
    /**
     * 银行名称
     */
    @ApiModelProperty(value = "银行名称", notes = "根据收款账户自动获取")
    @Size(max = 100, message = "{Size.BizDomesticOrderFinancialInfoAdd.bankName}")
    private String bankName;
    /**
     * 银行账户
     */
    @ApiModelProperty(value = "银行账户", notes = "根据收款账户自动获取")
    @Size(max = 64, message = "{Size.BizDomesticOrderFinancialInfoAdd.bankAccount}")
    private String bankAccount;
    /**
     * 银行地址
     */
    @ApiModelProperty(value = "银行地址", notes = "根据收款账户自动获取")
    private String bankAddress;

    /**
     * 开户行
     */
    private String bankOfDeposit;


}
