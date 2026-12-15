package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 预置职级 (MGradeLevel) 实体类
 *
 * @author lwk
 * @since 2026-06-09
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("m_grade_level")
@ApiModel(value = "MGradeLevel对象", description = "系统预置职级表")
public class MGradeLevel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("level_name")
    @ApiModelProperty("职级名称")
    private String levelName;

    @TableField("level_mark")
    @ApiModelProperty("职级代码")
    private String levelMark;

    @TableField("mark_num")
    @ApiModelProperty("职级数字")
    private Integer markNum;

    @TableField("level_full_mark")
    @ApiModelProperty("职级完整代码（代码+数字）")
    private String levelFullMark;

    @TableField("channel_id")
    @ApiModelProperty("所属职级通道ID")
    private Long channelId;

    @TableField("level_rank")
    @ApiModelProperty("职级层级：1基层、2骨干、3中层、4高层、5决策")
    private Integer levelRank;

    @TableField("enable")
    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @TableField("delete_flag")
    @ApiModelProperty("删除标志：0-正常，1-删除")
    private Integer deleteFlag;

    @TableField("create_by")
    @ApiModelProperty("创建人ID")
    private Long createBy;

    @TableField("create_time")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField("update_time")
    @ApiModelProperty("修改时间")
    private Date updateTime;

    @TableField("update_by")
    @ApiModelProperty("修改人ID")
    private Long updateBy;
}
