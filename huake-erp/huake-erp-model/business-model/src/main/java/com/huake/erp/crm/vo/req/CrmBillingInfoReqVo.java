package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author code-y
 * @version 1.0
 * @since 2022-11-29
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmBillingInfoReqVo", description = "客户开票信息查询参数实体类")
public class CrmBillingInfoReqVo extends PageVO {

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;

    /**
     * 开票名称
     */
    @ApiModelProperty("开票名称")
    private String billingName;

    /**
     * 纳税人识别号
     */
    @ApiModelProperty("纳税人识别号")
    private String taxpayerNo;

    /**
     * 开票地址
     */
    @ApiModelProperty("开票地址")
    private String billingAddress;

    /**
     * 电话
     */
    @ApiModelProperty("电话")
    private String telephone;

    /**
     * 开户行名称
     */
    @ApiModelProperty("开户行名称")
    private String bankName;

    /**
     * 银行账号
     */
    @ApiModelProperty("银行账号")
    private String bankAccount;

    /**
     * 禁用标志 0启用 1禁用
     */
    @ApiModelProperty("禁用标志 0启用 1禁用")
    private Integer billingStatus;

    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Integer defaultStatus;


}
