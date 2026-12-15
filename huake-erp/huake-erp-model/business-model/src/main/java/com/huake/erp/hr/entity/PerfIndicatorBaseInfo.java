package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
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
 * 绩效指标基本信息
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("perf_indicator_base_info")
@ApiModel(value = "PerfIndicatorBaseInfo对象", description = "绩效指标基本信息")
public class PerfIndicatorBaseInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 指标id
     */
    @ApiModelProperty(value = "指标id")
    @TableId(value = "indicator_id", type = IdType.ASSIGN_ID)
    private Long indicatorId;

    /**
     * 指标编码
     */
    @ApiModelProperty(value = "指标编码")
    @TableField("code")
    private String code;

    /**
     * 指标状态;0：禁用，1：启用
     */
    @ApiModelProperty(value = "指标状态;0：禁用，1：启用")
    @TableField("status")
    private Integer status;

    /**
     * 所属分类id
     */
    @ApiModelProperty(value = "所属分类id")
    @TableField("category_id")
    private Long categoryId;

    /**
     * 指标性质;1：定性指标，2：定量指标
     */
    @ApiModelProperty(value = "指标性质;1：定性指标，2：定量指标")
    @TableField("property")
    private Integer property;

    /**
     * 考核类型;1：岗位考核，2：部门考核，3：员工考核
     */
    @ApiModelProperty(value = "考核类型;1：岗位考核，2：部门考核，3：员工考核")
    @TableField("appraisal_type")
    private Integer appraisalType;

    /**
     * 考核周期;1：月度，2：季度，3：年度
     */
    @ApiModelProperty(value = "考核周期;1：月度，2：季度，3：年度")
    @TableField("appraisal_cycle")
    private Integer appraisalCycle;

    /**
     * 考核规则;1：按权重，2：按分值
     */
    @ApiModelProperty(value = "考核规则;0：按权重，1：按分值")
    @TableField("appraisal_rule")
    private Integer appraisalRule;

    /**
     * 考核权重/分值
     */
    @ApiModelProperty(value = "考核权重/分值")
    @TableField("weight_or_score")
    private String weightOrScore;

    /**
     * 数据来源
     */
    @ApiModelProperty(value = "数据来源")
    @TableField("data_sources")
    private String dataSources;

    /**
     * 考核指标
     */
    @ApiModelProperty(value = "考核指标")
    @TableField("appraisal_indicator")
    private String appraisalIndicator;

    /**
     * 考核细则
     */
    @ApiModelProperty(value = "考核细则")
    @TableField("by_law")
    private String byLaw;

    /**
     * 评估说明
     */
    @ApiModelProperty(value = "评估说明")
    @TableField("appraisal_notes")
    private String appraisalNotes;

    /**
     * 工作流程
     */
    @ApiModelProperty(value = "工作流程")
    @TableField("work_flow")
    private String workFlow;

    /**
     * 删除标志0：正常，1：删除
     */
    @ApiModelProperty(value = "删除标志0：正常，1：删除")
    @TableField("delete_flag")
    @TableLogic
    private Integer deleteFlag;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人")
    @TableField("create_by")
    private Long createBy;

    /**
     * 创建人姓名
     */
    @ApiModelProperty(value = "创建人姓名")
    @TableField("create_name")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 更新人
     */
    @ApiModelProperty(value = "更新人")
    @TableField("update_by")
    private Long updateBy;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间")
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;


}
