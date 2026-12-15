package com.huake.erp.model.system.vo.req;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.vo.BaseVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 联系人信息表新增视图实体类
 *
 * @author kimi
 * @since 2022-11-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SysContactVo", description = "联系人信息表新增实体类")
@EditModel
public class SysContactVo extends BaseVo {

    @Serial
    private static final long serialVersionUID = -839784693699348157L;
    /**
     * 联系人id
     */
    @ApiModelProperty(value = "联系人id")
    private Long contactId;
    /**
     * 联系人编号
     */
    @ApiModelProperty(value = "联系人编号")
    private String contactCode;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;
    /**
     * 所属模块id
     */
    @ApiModelProperty(value = "所属模块id")
    private Long moduleId;
    /**
     * 所属模块名称
     */
    @ApiModelProperty(value = "所属模块名称")
    @NotBlank(message = "{NotBlank.SysContactVo.moduleName}")
    private String moduleName;
    /**
     * 联系人名称
     */
    @ApiModelProperty(value = "联系人名称")
    @NotBlank(message = "{NotBlank.SysContactVo.contactName}")
    @Size(message = "{Size.SysContactVo.contactName}", max = 50)
    private String contactName;

    /**
     * 联系人状态 0 启用 1禁用
     */
    @TableField(value = "contact_status")
    @ApiModelProperty(value = "联系人状态 0 启用 1禁用")
    private Integer contactStatus;

    /**
     * 联系人性别 0男1女2未知
     */
    @ApiModelProperty(value = "联系人性别 0男1女0未知")
    private Integer sex;
    /**
     * 联系人职务
     */
    @Size(message = "{Size.SysContactVo.duty}", max = 50)
    @ApiModelProperty(value = "联系人职务")
    private String duty;
    /**
     * 常用邮箱
     */
    @ApiModelProperty(value = "常用邮箱")
    @Size(message = "{Size.SysContactVo.commonMail}", max = 255)
    @Email(message = "{Email.SysContactVo.commonMail}")
    @FieldName(value = "常用邮箱")
    private String commonMail;

    @TableField(value = "common_mail_domain")
    @ApiModelProperty(value = "常用邮箱域名")
    private String commonMailDomain;

    /**
     * 备用邮箱
     */
    @ApiModelProperty(value = "备用邮箱")
    @Size(message = "{Size.SysContactVo.alternativeMail}", max = 255)
    @Email(message = "{Email.SysContactVo.alternativeMail}")
    @FieldName(value = "备用邮箱")
    private String alternativeMail;

    @TableField(value = "alternative_mail_domain")
    @ApiModelProperty(value = "备用邮箱域名")
    private String alternativeMailDomain;

    /**
     * 是否默认联系人 0是 1否
     */
    @ApiModelProperty(value = "是否默认联系人 0是 1否")
    private Integer isDefault;

    @ApiModelProperty(value = "是否校验保存 False否 True是")
    private Boolean isCheckedSave;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @Size(message = "{Size.SysContactVo.remarks}", max = 255)
    private String remarks;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @ApiModelProperty("日历类型，1：阳历，2：阴历")
    private Integer calendarType;

    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    @ApiModelProperty("客户来源方式")
    private String customerSourceType;
    /**
     * 星级标签Code(字典值 sys_dict_data)
     */
    @ApiModelProperty("星级标签Code")
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    private String starLevelName;

    @ApiModelProperty("联系邮箱是否启用自动备份")
    private Boolean enableCommonMerge;

    @ApiModelProperty(value = "联系邮箱更新时间")
    private Date commonUpdateTime;

    @ApiModelProperty("备用邮箱是否启用自动备份")
    private Boolean enableAlternativeMerge;

    @ApiModelProperty(value = "备用邮箱更新时间")
    private Date alternativeUpdateTime;

    @ApiModelProperty(value = "删除状态")
    private Integer deleteFlag;
    /**
     * 联系方式详情集合
     */
    @ApiModelProperty("联系方式详情集合")
    private List<ContactTypeFiledValue> contactTypeList = CollUtil.newArrayList();
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}

