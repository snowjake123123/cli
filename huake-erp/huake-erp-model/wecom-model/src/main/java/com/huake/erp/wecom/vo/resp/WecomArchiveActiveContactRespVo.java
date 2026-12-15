package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 企微客户关联档案联系人分页响应。
 *
 * <p>字段与沟通服务ArchiveActiveContactRespVo保持一致，关联状态来自企微关系表。</p>
 *
 * @author sunxk
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微客户关联档案联系人分页响应")
public class WecomArchiveActiveContactRespVo extends BaseModel {

    @ApiModelProperty("联系人ID")
    private Long contactId;

    @ApiModelProperty("关系ID")
    private Long relationId;

    @ApiModelProperty("所属档案ID")
    private Long moduleId;

    @ApiModelProperty("所属模块名称")
    private String moduleName;

    @ApiModelProperty("联系人编号")
    private String contactCode;

    @ApiModelProperty("联系人名称")
    private String contactName;

    @ApiModelProperty("联系人状态：0启用、1禁用")
    private Integer contactStatus;

    @ApiModelProperty("联系人性别")
    private String sex;

    @ApiModelProperty("联系人职务")
    private String duty;

    @ApiModelProperty("联系邮箱")
    private String commonMail;

    @ApiModelProperty("联系邮箱域名")
    private String commonMailDomain;

    @ApiModelProperty("备用邮箱")
    private String alternativeMail;

    @ApiModelProperty("备用邮箱域名")
    private String alternativeMailDomain;

    @ApiModelProperty("是否默认联系人：0是、1否")
    private Integer isDefault;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @ApiModelProperty("日历类型：1阳历、2阴历")
    private Integer calendarType;

    @ApiModelProperty("档案名称")
    private String archiveName;

    @ApiModelProperty("档案类型")
    private Integer sourceBillType;

    @ApiModelProperty("档案编码")
    private String archiveCode;

    @ApiModelProperty("档案状态")
    private Integer archivesStatus;

    @ApiModelProperty("客户回收状态")
    private Integer recycleType = 0;

    @ApiModelProperty("客户来源名称")
    private String customerSourceName;

    @ApiModelProperty("客户来源方式")
    private String customerSourceType;

    @ApiModelProperty("星级标签Code")
    private Integer starLevel;

    @ApiModelProperty("星级标签名称")
    private String starLevelName;

    @ApiModelProperty("联系邮箱是否启用自动备份")
    private Boolean enableCommonMerge;

    @ApiModelProperty("联系邮箱更新时间")
    private Date commonUpdateTime;

    @ApiModelProperty("备用邮箱是否启用自动备份")
    private Boolean enableAlternativeMerge;

    @ApiModelProperty("备用邮箱更新时间")
    private Date alternativeUpdateTime;

    @ApiModelProperty("WhatsApp")
    private String whatsApp;

    @ApiModelProperty("手机号")
    private String phone;

    @ApiModelProperty("关联状态：0主关联、1普通关联、2未关联")
    private Integer relationStatus;
}
