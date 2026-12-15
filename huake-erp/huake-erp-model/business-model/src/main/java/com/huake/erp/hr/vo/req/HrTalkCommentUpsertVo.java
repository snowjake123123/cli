package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈动态评论发表请求（具有详情查看权限和任务修改权限的用户可评论，不受任务状态影响）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkCommentUpsertVo", description = "面谈动态评论发表请求")
public class HrTalkCommentUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 面谈任务id */
    @NotNull(message = "面谈任务id不能为空")
    @ApiModelProperty("面谈任务id")
    private Long talkId;

    /** 评论内容 */
    @NotBlank(message = "评论内容不能为空")
    @Size(max = 200, message = "评论内容长度不能超过200")
    @ApiModelProperty("评论内容")
    private String content;

    /** 父级评论id(回复时必填，顶层评论为空) */
    @ApiModelProperty("父级评论id(回复时必填，顶层评论为空)")
    private Long parentId;
}
