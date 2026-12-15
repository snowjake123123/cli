package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈动态评论删除请求（仅评论发布人可删除）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkCommentDeleteReqVo", description = "面谈动态评论删除请求")
public class HrTalkCommentDeleteReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "评论id不能为空")
    @ApiModelProperty("评论id")
    private Long id;
}
