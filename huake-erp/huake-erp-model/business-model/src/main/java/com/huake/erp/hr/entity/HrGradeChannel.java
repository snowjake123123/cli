package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 职级通道 (HrGradeChannel) 实体类
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_grade_channel")
@ApiModel(value = "HrGradeChannel对象", description = "职级通道表")
public class HrGradeChannel extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("channel_code")
    @ApiModelProperty("通道编号")
    private String channelCode;

    @TableField("channel_name")
    @ApiModelProperty("通道名称")
    private String channelName;

    @TableField("channel_mark")
    @ApiModelProperty("通道代码")
    private String channelMark;

    @TableField(value = "channel_category", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("通道类别 1-专业类2-管理类3-技术类4-合伙类")
    private Integer channelCategory;

    @TableField("parent_id")
    @ApiModelProperty("上级通道ID，0表示顶级")
    private Long parentId;

    @TableField("enable")
    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @TableField("sort_order")
    @ApiModelProperty("排序值")
    private Integer sortOrder;

    @TableField("org_id")
    @ApiModelProperty("所属组织ID")
    private Long orgId;
}
