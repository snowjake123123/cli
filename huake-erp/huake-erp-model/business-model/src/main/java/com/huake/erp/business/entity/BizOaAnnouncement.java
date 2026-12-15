package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 行政-通知公告主表实体
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@TableName("biz_oa_announcement")
@ApiModel(value = "行政-通知公告主表实体")
public class BizOaAnnouncement extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "公告ID")
    @TableId(value = "announcement_id", type = IdType.ASSIGN_ID)
    private Long announcementId;

    @ApiModelProperty(value = "公告编号")
    private String noticeCode;

    @ApiModelProperty(value = "公告标题")
    private String title;

    @ApiModelProperty(value = "内容分类:1制度规范类 2公示通报类 3事务通知类 4文化宣导类")
    private Integer contentCategory;

    @ApiModelProperty(value = "信息类别:1通知 2公告")
    private Integer noticeAttr;

    @ApiModelProperty(value = "紧急程度:1普通 2重要 3紧急")
    private Integer announceLevel;

    @ApiModelProperty(value = "公告内容(富文本HTML)")
    private String content;

    @ApiModelProperty(value = "发布范围:1全体员工 2指定部门 3指定人员 4指定角色")
    private Integer scopeType;

    @ApiModelProperty(value = "发布范围描述")
    private String scopeDesc;

    @ApiModelProperty(value = "发布方式:1立即发布 2定时发布")
    private Integer publishType;

    @ApiModelProperty(value = "发布/生效时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @TableField(value = "publish_time", updateStrategy = FieldStrategy.ALWAYS)
    private Date publishTime;

    @ApiModelProperty(value = "有效开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date validStartTime;

    @ApiModelProperty(value = "到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date expireTime;

    @ApiModelProperty(value = "是否置顶:0否 1是")
    @TableField("is_pin")
    private Boolean isPin;

    @ApiModelProperty(value = "置顶时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "pin_time", updateStrategy = FieldStrategy.ALWAYS)
    private Date pinTime;

    @ApiModelProperty(value = "是否要求接收人确认已读:0否 1是")
    @TableField("is_read_confirm")
    private Boolean isReadConfirm;

    @ApiModelProperty(value = "状态:1草稿 2审核中 3已发布 4待发布 6已归档 7已删除")
    private Integer status;

    @ApiModelProperty(value = "当前发布版本号(每次发布+1，作为阅读/确认/消息的统计边界)")
    private Integer publishVersion;

    @ApiModelProperty(value = "删除前生命周期状态(用于回收站恢复:1草稿 4待发布 3已发布)")
    private Integer preDeleteStatus;

    @ApiModelProperty(value = "乐观锁版本号")
    @Version
    private Integer version;

    @ApiModelProperty(value = "PCS流程模型ID(0=未启用审核)")
    private Long instanceId;

    @ApiModelProperty(value = "PCS流程状态，详见PcsFlowStateEnum")
    private Integer flowStatus;

    @ApiModelProperty(value = "审核人ID")
    private Long auditBy;

    @ApiModelProperty(value = "审核人姓名")
    private String auditName;

    @ApiModelProperty(value = "审核时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date auditTime;

    @ApiModelProperty(value = "发布人ID")
    private Long publisherId;

    @ApiModelProperty(value = "发布人姓名")
    private String publisherName;

    @ApiModelProperty(value = "归档人ID")
    private Long archiveBy;

    @ApiModelProperty(value = "归档人姓名")
    private String archiveName;

    @ApiModelProperty(value = "归档日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date archiveDate;

    @ApiModelProperty(value = "删除时间(进入回收站)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deletedTime;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;

    @ApiModelProperty(value = "创建人姓名")
    private String createName;
}
