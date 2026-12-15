package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 行政-通知公告发布范围明细实体（指定部门/指定人员）
 *
 * @author huake
 * @since 2026-08-17
 */
@Getter
@Setter
@TableName("biz_oa_announcement_scope")
@ApiModel(value = "行政-通知公告发布范围明细实体")
public class BizOaAnnouncementScope extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "公告ID")
    private Long announcementId;

    @ApiModelProperty(value = "范围类型:2指定部门 3指定人员")
    private Integer scopeType;

    @ApiModelProperty(value = "发布版本号，0表示草稿范围")
    private Integer publishVersion;

    @ApiModelProperty(value = "目标ID(部门ID或人员ID)")
    private Long targetId;

    @ApiModelProperty(value = "目标名称(部门/人员名)")
    private String targetName;

    @ApiModelProperty(value = "接收人解析来源:DEPT/USER/ROLE")
    private String sourceType;
}
