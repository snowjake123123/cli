package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 职级变更表
 *
 * @author lwk
 * @since 2026-07-15
 */
@Data
@TableName("hr_grade_level_change")
@ApiModel(value = "HrGradeLevelChange对象", description = "职级变更表")
public class HrGradeLevelChange implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("archive_id")
    @ApiModelProperty("档案ID（关联主表）")
    private Long archiveId;

    @ApiModelProperty("档案职级主键ID")
    private Long archiveLevelId;

    @TableField("level_name")
    @ApiModelProperty("职级名称")
    private String levelName;

    @TableField("level_full_mark")
    @ApiModelProperty("职级完整代码（代码+数字）")
    private String levelFullMark;

    @TableField("channel_category")
    @ApiModelProperty("通道类别 1-专业类2-管理类3-技术类4-合伙类")
    private Integer channelCategory;

    @TableField("is_default")
    @ApiModelProperty("是否初始职级，1是，0否")
    private Integer isDefault;

    @TableField("change_type")
    @ApiModelProperty("变更类型：1-晋升，2-降级，3-平调，null-初始职级")
    private Integer changeType;

    @TableField("sort_order")
    @ApiModelProperty("排序值")
    private Integer sortOrder;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField("update_by")
    @ApiModelProperty("更新人")
    private Long updateBy;

    @TableField("update_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("更新时间")
    private Date updateTime;

    @TableField("operate_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("操作日期")
    private Date operateTime;
}
