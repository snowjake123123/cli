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
 * 工作报告中心-报告动态
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_record_activity")
@ApiModel(value = "CoWrRecordActivity对象", description = "工作报告中心-报告动态")
@Setter
@Getter
public class CoWrRecordActivity extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 动态ID
     */
    @TableId(value = "activity_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("动态ID")
    private Long activityId;

    /**
     * 报告ID
     */
    @ApiModelProperty("报告ID")
    private Long recordId;

    /**
     * 版本ID
     */
    @ApiModelProperty("版本ID")
    private Long versionId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 动态类型：1提交 2撤回 3退回 4审阅 5已读 6评论 7归档 8解除归档
     */
    @ApiModelProperty("动态类型 1提交 2撤回 3退回 4审阅 5已读 6评论 7归档 8解除归档")
    private Integer activityType;

    /**
     * 操作人ID
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;

    /**
     * 父评论ID（回复时使用）
     */
    @ApiModelProperty("父评论ID")
    private Long parentId;

    /**
     * 操作人姓名（系统操作为"系统"）
     */
    @ApiModelProperty("操作人姓名")
    private String operatorName;

    /**
     * 内容（评论≤2000；审阅意见≤100；退回原因≤100）
     */
    @ApiModelProperty("内容")
    private String content;

    /**
     * 原因（退回/解除归档）
     */
    @ApiModelProperty("原因")
    private String reason;

    /**
     * 客户端幂等令牌（评论）
     */
    @ApiModelProperty("客户端幂等令牌")
    private String clientToken;
}
