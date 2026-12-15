package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.dto.BizOaAnnouncementScopeDto;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 公告详情响应
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@ToString
@ApiModel("公告详情响应")
public class BizOaAnnouncementDetailVo {

    @ApiModelProperty(value = "公告ID")
    private Long announcementId;

    @ApiModelProperty(value = "公告编号")
    private String noticeCode;

    @ApiModelProperty(value = "公告标题")
    private String title;

    @ApiModelProperty(value = "发文类型名称")
    private String noticeTypeName;

    @ApiModelProperty(value = "内容分类 1制度规范类 2公示通报类 3事务通知类 4文化宣导类")
    private Integer contentCategory;

    @ApiModelProperty(value = "内容分类名称")
    private String contentCategoryName;

    @ApiModelProperty(value = "信息类别 1通知 2公告")
    private Integer noticeAttr;

    @ApiModelProperty(value = "信息类别名称")
    private String noticeAttrName;

    @ApiModelProperty(value = "紧急程度 1普通 2重要 3紧急")
    private Integer announceLevel;

    @ApiModelProperty(value = "紧急程度名称")
    private String announceLevelName;

    @ApiModelProperty(value = "公告内容")
    private String content;

    @ApiModelProperty(value = "发布范围 1全体员工 2指定部门 3指定人员 4指定角色")
    private Integer scopeType;

    @ApiModelProperty(value = "发布范围描述")
    private String scopeDesc;

    @ApiModelProperty(value = "发布范围明细")
    private List<BizOaAnnouncementScopeDto> scopeList;

    @ApiModelProperty(value = "附件列表")
    private List<BizFileResp> attachmentList;

    @ApiModelProperty(value = "正文图片列表")
    private List<BizFileResp> contentImageList;

    @ApiModelProperty(value = "发布方式 1立即发布 2定时发布")
    private Integer publishType;

    @ApiModelProperty(value = "发布时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date publishTime;

    @ApiModelProperty(value = "有效开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date validStartTime;

    @ApiModelProperty(value = "到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expireTime;

    @ApiModelProperty(value = "是否置顶")
    private Boolean isPin;

    @ApiModelProperty(value = "置顶时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date pinTime;

    @ApiModelProperty(value = "是否要求接收人确认已读")
    private Boolean isReadConfirm;

    @ApiModelProperty(value = "状态 1草稿 2审核中 3已发布 4待发布 6已归档 7已删除")
    private Integer status;

    @ApiModelProperty(value = "状态名称")
    private String statusName;

    @ApiModelProperty(value = "当前发布版本号")
    private Integer publishVersion;

    @ApiModelProperty(value = "是否已失效(展示标签，非生命周期状态)")
    private Boolean expired;

    @ApiModelProperty(value = "PCS流程状态")
    private Integer flowStatus;

    @ApiModelProperty(value = "PCS流程状态名称")
    private String flowStatusName;

    @ApiModelProperty(value = "发布人ID")
    private Long publisherId;

    @ApiModelProperty(value = "发布人头像")
    private String publisherAvatar;

    @ApiModelProperty(value = "发布人姓名")
    private String publisherName;

    @ApiModelProperty(value = "创建人姓名")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "审核人姓名")
    private String auditName;

    @ApiModelProperty(value = "审核时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date auditTime;

    @ApiModelProperty(value = "归档人姓名")
    private String archiveName;

    @ApiModelProperty(value = "归档日期")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date archiveDate;

    @ApiModelProperty(value = "删除时间(进入回收站)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deletedTime;

    @ApiModelProperty(value = "接收总人数")
    private Long readTotal;

    @ApiModelProperty(value = "已读人数")
    private Long readCount;

    @ApiModelProperty(value = "当前用户是否已读")
    private Boolean currentUserRead;

    @ApiModelProperty(value = "当前用户是否已确认已知晓")
    private Boolean currentUserConfirm;

    @ApiModelProperty(value = "可见范围内是否包含当前用户")
    private Boolean containCurrentUser;
}
