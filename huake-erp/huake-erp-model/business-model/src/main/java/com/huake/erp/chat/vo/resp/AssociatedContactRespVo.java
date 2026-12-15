package com.huake.erp.chat.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-11-26
 */
@Getter
@Setter
public class AssociatedContactRespVo {

    @ApiModelProperty("联系人ID")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("性别编码（0:男, 1:女, 2:未知）")
    private Integer sex;

    @ApiModelProperty("性别显示标签（如：男、女）")
    private String dictLabel;

    @ApiModelProperty("职务/岗位")
    private String duty;

    @ApiModelProperty("常用邮箱")
    private String commonMail;

    @ApiModelProperty("备用邮箱")
    private String alternativeMail;

    @ApiModelProperty("是否默认联系人（0:否, 1:是）")
    private Integer isDefault;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("联系方式类型辅助ID（如微信、WhatsApp 的配置ID）")
    private Long auxId;

    @ApiModelProperty("联系方式类型名称（如：微信、WhatsApp、联系电话）")
    private String auxName;

    @ApiModelProperty("联系方式类型编码（如：WECHAT, WHATSAPP, PHONE）")
    private String contactTypeCode;

    @ApiModelProperty("联系方式的具体值（如手机号、微信号、WhatsApp号）")
    private String value;

    @ApiModelProperty("是否为主关联 WhatsApp（true: 是, false: 否, null: 未关联）")
    private Boolean isPrimaryWhatsApp;
}
