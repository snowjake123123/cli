package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;


/**
 * 客户开票信息响应视图类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-29
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "客户开票信息响应视图类")
public class CrmBillingInfoPageVo extends BaseModel {

    /**
     * 开票信息id
     */
    @ApiModelProperty("开票信息id")
    private Long billingId;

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
     * 开票邮箱
     */
    @ApiModelProperty("开票邮箱")
    private String invoicingEmail;

    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Integer defaultStatus;

    /**
     * 删除标志 0未刪除 1已刪除
     */
    @ApiModelProperty("删除的标志")
    private Integer deleteFlag;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 更新人姓名
     */
    @ApiModelProperty("更新人姓名")
    private String updateName;

}
