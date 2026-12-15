package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-报告动态返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrActivityRespVo", description = "工作报告中心-报告动态返回数据")
public class CoWrActivityRespVo implements Serializable {

    @ApiModelProperty("动态ID")
    private Long activityId;

    @ApiModelProperty("动态ID（前端树形展示字段）")
    private Long id;

    @ApiModelProperty("父评论ID")
    private Long parentId;

    @ApiModelProperty("评论类型 1动态 2评论")
    private Integer commentType;

    @ApiModelProperty("创建人ID（前端评论删除权限用）")
    private Long createBy;

    @ApiModelProperty("动态类型 1提交 2撤回 3退回 4审阅 5已读 6评论 7归档 8解除归档")
    private Integer activityType;

    @ApiModelProperty("动态类型名称")
    private String activityTypeName;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("操作人姓名")
    private String operatorName;

    @ApiModelProperty("内容")
    private String content;

    @ApiModelProperty("原因")
    private String reason;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
