package com.huake.erp.hr.entity;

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
 * 职级 (HrGradeLevel) 实体类
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_grade_level")
@ApiModel(value = "HrGradeLevel对象", description = "职级表")
public class HrGradeLevel extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("level_code")
    @ApiModelProperty("职级编号")
    private String levelCode;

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
    @ApiModelProperty("职级完整代码")
    private String levelFullMark;

    @TableField("channel_id")
    @ApiModelProperty("所属职级通道ID")
    private Long channelId;

    @TableField("level_rank")
    @ApiModelProperty("职级层级")
    private Integer levelRank;

    @TableField("enable")
    @ApiModelProperty("启用状态：0-启用，1-禁用")
    private Integer enable;

    @TableField("org_id")
    @ApiModelProperty("所属组织ID")
    private Long orgId;
}
