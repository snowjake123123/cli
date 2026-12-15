package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈动态评论分页请求（GGXM-2771 重构 R-04）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkCommentPageReqVo", description = "面谈动态评论分页请求")
public class HrTalkCommentPageReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "面谈任务id不能为空")
    @ApiModelProperty("面谈任务id")
    private Long talkId;
}
