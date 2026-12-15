package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 联系人信息表(SysCustomerContact)实体类
 *
 * @author kimi
 * @since 2022-11-29
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_contact")
@ApiModel(value = "SysContact", description = "联系人信息表实体类")
public class SysContact extends BaseModel {

    @Serial
    private static final long serialVersionUID = -38549150139605705L;
    /**
     * 联系人id
     */
    @TableId(value = "contact_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "联系人id")
    private Long contactId;
    /**
     * 所属模块id
     */
    @TableField(value = "module_id")
    @ApiModelProperty(value = "所属模块id")
    private Long moduleId;
    /**
     * 所属模块名称
     */
    @ApiModelProperty(value = "所属模块名称")
    private String moduleName;
    /**
     * 联系人编号
     */
    @ApiModelProperty(value = "联系人编号")
    private String contactCode;
    /**
     * 联系人名称
     */
    @TableField(value = "contact_name")
    @ApiModelProperty(value = "联系人名称")
    private String contactName;
    /**
     * 联系人状态 0 启用 1禁用
     */
    @TableField(value = "contact_status")
    @ApiModelProperty(value = "联系人状态 0 启用 1禁用")
    private Integer contactStatus;
    /**
     * 联系人性别 0男1女
     */
    @TableField(value = "sex")
    @ApiModelProperty(value = "联系人性别 0男1女0未知")
    private String sex;
    /**
     * 联系人职务
     */
    @TableField(value = "duty")
    @ApiModelProperty(value = "联系人职务")
    private String duty;

    /**
     * 联系邮箱
     */
    @TableField(value = "common_mail")
    @ApiModelProperty(value = "联系邮箱")
    private String commonMail;

    @TableField(value = "common_mail_domain")
    @ApiModelProperty(value = "联系邮箱域名")
    private String commonMailDomain;
    /**
     * 备用邮箱
     */
    @TableField(value = "alternative_mail")
    @ApiModelProperty(value = "备用邮箱")
    private String alternativeMail;

    @TableField(value = "alternative_mail_domain")
    @ApiModelProperty(value = "备用邮箱域名")
    private String alternativeMailDomain;

    /**
     * 是否默认联系人 0是 1否
     */
    @TableField(value = "is_default")
    @ApiModelProperty(value = "是否默认联系人 0是 1否")
    private Integer isDefault;
    /**
     * 备注
     */
    @TableField(value = "remarks")
    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @ApiModelProperty("日历类型，1：阳历，2：阴历")
    private Integer calendarType;

    @ApiModelProperty("档案名称 客户名称、业务伙伴名称")
    @TableField(exist = false)
    private String archiveName;

    @ApiModelProperty("档案类型 (BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:服务商")
    @TableField(exist = false)
    private Integer sourceBillType;

    @ApiModelProperty("档案编码 客户编码、业务伙伴编码")
    @TableField(exist = false)
    private String archiveCode;

    @ApiModelProperty("档案状态")
    @TableField(exist = false)
    private Integer archivesStatus;

    @ApiModelProperty("客户回收状态")
    @TableField(exist = false)
    private Integer recycleType = 0;

    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    @ApiModelProperty("客户来源方式")
    private String customerSourceType;

    /**
     * 星级标签Code(字典值 sys_dict_data)
     */
    @ApiModelProperty("星级标签Code")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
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

    public String getCommonMailLower() {
        if (commonMail == null) {
            return "";
        }
        return commonMail.toLowerCase();
    }

    public String getAlternativeMailLower() {
        if (alternativeMail == null) {
            return "";
        }
        return alternativeMail.toLowerCase();
    }
}

