package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * 组织信息表(SysOrganization)实体类
 *
 * @author sunxk
 * @since 2022-12-20
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_organization")
@ApiModel(value = "SysOrganization", description = "组织信息表")
public class SysOrganization extends BaseModel {

    @Serial
    private static final long serialVersionUID = -71009621006503548L;

    @ApiModelProperty("组织id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysOrganization.orgId}")
    @TableId
    private Long orgId;
    /**
     * 组织名称
     */
    @ApiModelProperty("组织名称")
    @NotBlank(message = "{NotBlank.SysOrganization.orgName}")
    @Size(max = NumberConstants.FIFTY, message = "{Size.SysOrganization.orgName}")
    private String orgName;

    @ApiModelProperty("工号")
    @TableField("org_no")
    private String orgNo;
    /**
     * 父组织id
     */
    @ApiModelProperty("父组织id")
    @NotNull(message = "{NotNull.SysOrganization.parentId}")
    private Long parentId;
    /**
     * 组织编号
     */
    @ApiModelProperty("组织编号")
    private String orgCode;
    /**
     * 中文地址
     */
    @ApiModelProperty("中文地址")
    @NotBlank(message = "{NotBlank.SysOrganization.addressCn}")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.SysOrganization.addressCn}")
    private String addressCn;
    /**
     * 英文地址
     */
    @NotBlank(message = "{NotBlank.SysOrganization.addressEn}")
    @ApiModelProperty("英文地址")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.SysOrganization.addressEn}")
    private String addressEn;

    @NotBlank(message = "{NotBlank.SysOrganization.registeredAddress}")
    @ApiModelProperty("注册地址")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.SysOrganization.registeredAddress}")
    private String registeredAddress;
    /**
     * 海关编码
     */
    @ApiModelProperty("海关编码")
    @Size(max = NumberConstants.TEN, message = "{Size.SysOrganization.customsCode}")
    private String customsCode;
    /**
     * 邮政编码
     */
    @NotBlank(message = "{NotBlank.SysOrganization.postCode}")
    @ApiModelProperty("邮政编码")
    @Size(max = NumberConstants.TWENTY, message = "{Size.SysOrganization.postCode}")
    private String postCode;
    /**
     * 企业网址
     */
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.SysOrganization.website}")
    @NotBlank(message = "{NotBlank.SysOrganization.website}")
    @ApiModelProperty("企业网址")
    private String website;
    /**
     * 营销网址
     */
    @NotBlank(message = "{NotBlank.SysOrganization.marketingWebsite}")
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.SysOrganization.marketingWebsite}")
    @ApiModelProperty("营销网址")
    private String marketingWebsite;
    /**
     * 检验检疫号
     */
    @Size(max = NumberConstants.TWENTY, message = "{Size.SysOrganization.inspectionQuarantineNo}")
    @ApiModelProperty("检验检疫号")
    private String inspectionQuarantineNo;
    /**
     * 组织英文名称
     */
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.SysOrganization.orgNameEn}")
    @ApiModelProperty("组织英文名称")
    private String orgNameEn;
    /**
     * 法人中文姓名
     */
    @Size(max = NumberConstants.TWENTY, message = "{Size.SysOrganization.legalPersonCn}")
    @NotBlank(message = "{NotBlank.SysOrganization.legalPersonCn}")
    @ApiModelProperty("法人中文姓名")
    private String legalPersonCn;
    /**
     * 法人英文姓名
     */
    @Size(max = NumberConstants.FIFTY, message = "{Size.SysOrganization.legalPersonEn}")
    @ApiModelProperty("法人英文姓名")
    private String legalPersonEn;
    /**
     * 营业执照
     */
    @Size(max = NumberConstants.SIXTY, message = "{Size.SysOrganization.businessLicense}")
    @NotBlank(message = "{NotBlank.SysOrganization.businessLicense}")
    @ApiModelProperty("营业执照")
    private String businessLicense;
    /**
     * 联系电话
     */
    @Size(max = NumberConstants.ELEVEN, message = "{Size.SysOrganization.phone}")
    @NotBlank(message = "{NotBlank.SysOrganization.phone}")
    @ApiModelProperty("联系电话")
    private String phone;
    /**
     * 公司总机
     */
    @Size(max = NumberConstants.FIFTY, message = "{Size.SysOrganization.fax}")
    @ApiModelProperty("公司总机")
    private String fax;
    /**
     * 电子邮件
     */
    @Size(max = NumberConstants.ONE_HUNDRED, message = "{Size.SysOrganization.email}")
    @ApiModelProperty("电子邮件")
    @NotBlank(message = "{NotBlank.SysOrganization.email}")
    @Email
    private String email;
    /**
     * 备注
     */
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.SysOrganization.remarks}")
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 公章地址
     */
    @ApiModelProperty("公章")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long officialSealRelatedId;
    /**
     * 合同专用章
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("合同专用章")
    private Long contractualOfficialSealRelatedId;
    /**
     * 财务专用章
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("财务专用章")
    private Long financialSealRelatedId;
    /**
     * logo
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("公司logo")
    private Long logoRelatedId;

    @TableField(value = "header_logo_related_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("页眉logo")
    private Long headerLogoRelatedId;

    /**
     * 自定义章一
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义章一")
    private Long customSeal1RelatedId;

    /**
     * 自定义章二
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义章二")
    private Long customSeal2RelatedId;

    /**
     * 自定义章三
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("自定义章三")
    private Long customSeal3RelatedId;
    /**
     * 负责人id
     */
    @ApiModelProperty("负责人id")
    private Long masterPerson;
    /**
     * 组织状态 0启用 1停用
     */
    @ApiModelProperty("组织状态 0启用 1停用")
    private Integer isEnabled;

    @ApiModelProperty("初始密码")
    @NotBlank(message = "{NotBlank.SysOrganization.initPassword}")
    private String initPassword;

    @ApiModelProperty("系统标题")
    private String systemTitle;

    @ApiModelProperty("登录页背景图")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long loginBackgroundRelatedId;

    /**
     * 公章地址
     */
    @ApiModelProperty("公章")
    @TableField(exist = false)
    private Long officialSeal;
    /**
     * 合同专用章
     */
    @ApiModelProperty("合同专用章")
    @TableField(exist = false)
    private Long contractualOfficialSeal;
    /**
     * logo
     */
    @TableField(exist = false)
    @ApiModelProperty("公司logo")
    private Long logo;

    @TableField(exist = false)
    @ApiModelProperty("页眉logo")
    private Long headerLogo;

    @ApiModelProperty("登录页背景图")
    @TableField(exist = false)
    private Long loginBackground;
}

