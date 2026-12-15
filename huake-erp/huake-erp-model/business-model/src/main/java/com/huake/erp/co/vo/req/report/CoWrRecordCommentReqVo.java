package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-报告评论参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordCommentReqVo", description = "工作报告中心-报告评论参数")
public class CoWrRecordCommentReqVo implements Serializable {

    @ApiModelProperty("报告ID")
    private Long recordId;

    @ApiModelProperty("版本ID")
    private Long versionId;

    @ApiModelProperty("评论内容（≤2000）")
    private String content;

    @ApiModelProperty("父评论ID（回复时传）")
    private Long parentId;

    @ApiModelProperty("客户端幂等令牌")
    private String clientToken;
}
