package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级等级映射表
 * 比较分值+通道+职级的三元组，同一分值下的职级视为等级相当
 * 员工拥有多个职级时，系统取分值最高的作为主职级
 *
 * @author lwk
 * @since 2026-07-03
 */
@Data
@TableName("hr_grade_level_mapping")
@ApiModel(value = "HrGradeLevelMapping对象", description = "职级等级映射表")
public class HrGradeLevelMapping implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("compare_score")
    @ApiModelProperty("比较分值")
    private Integer compareScore;

    @TableField("level_id")
    @ApiModelProperty("职级ID")
    private Long levelId;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField(exist = false)
    private String channelName;
}
