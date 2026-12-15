package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 行政-通知公告接收人/已读记录实体
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@TableName("biz_oa_announcement_read")
@ApiModel(value = "行政-通知公告接收人/已读记录实体")
public class BizOaAnnouncementRead extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "公告ID")
    private Long announcementId;

    @ApiModelProperty(value = "发布版本号(该接收人记录所属的发布版本)")
    private Integer publishVersion;

    @ApiModelProperty(value = "接收人用户ID")
    private Long userId;

    @ApiModelProperty(value = "接收人姓名快照")
    private String realName;

    @ApiModelProperty(value = "是否已读:0未读 1已读")
    private Boolean readFlag;

    @ApiModelProperty(value = "已读时间(最后一次打开查看时间)")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date readTime;

    @ApiModelProperty(value = "首次打开时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date firstReadTime;

    @ApiModelProperty(value = "接收人快照命中来源:ALL/DEPT/USER/ROLE")
    private String sourceType;

    @ApiModelProperty(value = "是否已确认已知晓:0否 1是")
    private Boolean confirmFlag;

    @ApiModelProperty(value = "确认人ID")
    private Long confirmBy;

    @ApiModelProperty(value = "确认时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date confirmTime;
}
