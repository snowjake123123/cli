package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-项目方案评论参数
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectCommentReqVo", description = "工作报告中心-项目方案评论参数")
public class CoWrProjectCommentReqVo implements Serializable {

    @ApiModelProperty("项目方案ID")
    private Long projectId;

    @ApiModelProperty("评论内容（≤2000）")
    private String content;

    @ApiModelProperty("父评论ID（回复时传）")
    private Long parentId;

    @ApiModelProperty("客户端幂等令牌")
    private String clientToken;
}
