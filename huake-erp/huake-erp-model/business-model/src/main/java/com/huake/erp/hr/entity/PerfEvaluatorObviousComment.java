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

import java.io.Serializable;
import java.util.Date;

/**
 * 绩效评估评估小结
 *
 * @author heyangyang
 * @since 2024-08-20
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("perf_evaluator_obvious_comment")
@ApiModel(value = "PerfEvaluatorObviousComment对象", description = "绩效评估评估小结")
public class PerfEvaluatorObviousComment implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 点评id
     */
    @ApiModelProperty(value = "点评id")
    @TableId(value = "obvious_comment_id", type = IdType.ASSIGN_ID)
    private Long obviousCommentId;

    /**
     * 绩效评估id
     */
    @ApiModelProperty(value = "绩效评估id")
    private Long evaluationId;

    /**
     * 绩效评估人id
     */
    @ApiModelProperty(value = "绩效评估人id")
    @TableField("obvious_id")
    private Long obviousId;

    /**
     * 点评内容
     */
    @ApiModelProperty(value = "点评内容")
    @TableField("comment_content")
    private String commentContent;

    /**
     * 逻辑删除标志
     */
    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleteFlag;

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
