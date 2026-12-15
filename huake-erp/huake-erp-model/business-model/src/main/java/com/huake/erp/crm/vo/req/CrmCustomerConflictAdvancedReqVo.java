package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 冲突查询高级搜索
 *
 * @author heyangyang
 * @since 2024-04-28
 */
@Getter
@Setter
@EqualsAndHashCode
@ApiModel(value = "CrmCustomerConflictAdvancedReqVo", description = "客户冲突查询")
public class CrmCustomerConflictAdvancedReqVo implements Serializable {

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称")
    private String customerName;

    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称检索 移除所有空格(前后、中间)", hidden = true)
    private String customerNameRemoveSpace;

    /**
     * 客户简称
     */
    @ApiModelProperty(value = "客户简称")
    private String customerShortName;

    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人")
    private String contactName;

    /**
     * 公司网址
     */
    @ApiModelProperty(value = "公司网址")
    private String website;

    /**
     * 证件号码
     */
    @ApiModelProperty(value = "证件号")
    private String certificatesNo;

    /**
     * 公司总机
     */
    @ApiModelProperty(value = "公司总机")
    private String telephone;

    /**
     * 是否需要查詢详细
     */
    @ApiModelProperty(value = "是否需要查詢详细", hidden = true)
    private Boolean detail;
    /**
     * 联系电话
     */
    @ApiModelProperty(value = "联系电话")
    private String mobilePhone;

    /**
     * 联系邮箱
     */
    @ApiModelProperty(value = "联系邮箱")
    private String commonMail;

    /**
     * 备用邮箱
     */
    @ApiModelProperty(value = "备用邮箱")
    private String alternativeMail;

    /**
     * 是否查询客户详情
     */
    @ApiModelProperty(value = "是否查询联系人信息", hidden = true)
    private Boolean contact;

    /**
     * 固定座机
     */
    @ApiModelProperty(value = "固定座机")
    private String fixedPhone;

    /**
     * whatsapp
     */
    @ApiModelProperty(value = "whatsapp")
    private String whatsapp;

    /**
     * alitm
     */
    @ApiModelProperty(value = "alitm")
    private String aliThousandsOfCows;

    /**
     * qq
     */
    @ApiModelProperty(value = "qq")
    private String qq;

    /**
     * 是否查询联系人详情
     */
    @ApiModelProperty(value = "是否查询联系人详情", hidden = true)
    private Boolean contactDetail;
}
