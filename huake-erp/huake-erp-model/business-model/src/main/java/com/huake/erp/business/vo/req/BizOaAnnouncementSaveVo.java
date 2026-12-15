package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.dto.BizOaAnnouncementScopeDto;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 公告保存(Save)/提交(Submit)入参
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@ToString
@ApiModel("公告保存入参")
public class BizOaAnnouncementSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "公告ID，新增时不传")
    private Long announcementId;

    @NotBlank(message = "{NotBlank.BizOaAnnouncementSaveVo.title}")
    @ApiModelProperty(value = "公告标题", required = true)
    private String title;

    @ApiModelProperty(value = "内容分类:1制度规范类 2公示通报类 3事务通知类 4文化宣导类")
    private Integer contentCategory;

    @NotNull(message = "{NotNull.BizOaAnnouncementSaveVo.noticeAttr}")
    @ApiModelProperty(value = "信息类别:1通知 2公告", required = true)
    private Integer noticeAttr;

    @ApiModelProperty(value = "紧急程度:1普通 2重要 3紧急", example = "1")
    private Integer announceLevel;

    @ApiModelProperty(value = "公告内容(富文本HTML)")
    private String content;

    @NotNull(message = "{NotNull.BizOaAnnouncementSaveVo.scopeType}")
    @ApiModelProperty(value = "发布范围:1全体员工 2指定部门 3指定人员 4指定角色", required = true)
    private Integer scopeType;

    @ApiModelProperty(value = "发布范围明细(指定部门/人员/角色时必传)")
    private List<BizOaAnnouncementScopeDto> scopeList;

    @ApiModelProperty(value = "附件文件ID列表(上传控件选中的文件)")
    private List<BizFileReq> attachmentFileIds;

    @ApiModelProperty(value = "正文图片文件ID列表(富文本编辑器内图片)")
    private List<BizFileReq> contentFileIds;

    @NotNull(message = "{NotNull.BizOaAnnouncementSaveVo.publishType}")
    @ApiModelProperty(value = "发布方式:1立即发布 2定时发布", required = true)
    private Integer publishType;

    @ApiModelProperty(value = "发布/生效时间(定时发布时必传)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date publishTime;

    @ApiModelProperty(value = "到期时间(可空)")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expireTime;

    @ApiModelProperty(value = "是否置顶", example = "false")
    private Boolean isPin;

    @ApiModelProperty(value = "置顶时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date pinTime;

    @ApiModelProperty(value = "是否要求接收人确认已读(已知晓一键确认)", example = "false")
    private Boolean isReadConfirm;

    @ApiModelProperty(value = "PCS流程模型ID(0=未启用审核)")
    private Long instanceId;

    @ApiModelProperty(value = "公告编号")
    private String noticeCode;
}
