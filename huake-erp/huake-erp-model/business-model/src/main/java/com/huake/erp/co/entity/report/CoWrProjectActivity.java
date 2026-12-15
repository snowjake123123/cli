package com.huake.erp.co.entity.report;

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
 * 工作报告中心-项目方案动态（提交/撤回/评论/实施状态更新）
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@TableName("co_wr_project_activity")
@ApiModel(value = "CoWrProjectActivity对象", description = "工作报告中心-项目方案动态")
@Setter
@Getter
public class CoWrProjectActivity extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 动态ID
     */
    @TableId(value = "activity_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("动态ID")
    private Long activityId;

    /**
     * 项目方案ID
     */
    @ApiModelProperty("项目方案ID")
    private Long projectId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 动态类型：1提交审批 2撤回 3评论 4更新实施状态
     */
    @ApiModelProperty("动态类型 1提交审批 2撤回 3评论 4更新实施状态")
    private Integer activityType;

    /**
     * 父评论ID（回复时）
     */
    @ApiModelProperty("父评论ID")
    private Long parentId;

    /**
     * 操作人ID
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;

    /**
     * 操作人姓名
     */
    @ApiModelProperty("操作人姓名")
    private String operatorName;

    /**
     * 内容（评论≤2000）
     */
    @ApiModelProperty("内容")
    private String content;

    /**
     * 客户端幂等令牌
     */
    @ApiModelProperty("客户端幂等令牌")
    private String clientToken;
}
