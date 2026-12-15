package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.PerfEvaluatorObviousComment;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 评估小结详情返回类
 *
 * @author heyangyang
 * @since 2024-08-26
 */
@Getter
@Setter
@ToString
@ApiModel(description = "评估小结详情返回类", value = "PerfEvaluatorObviousCommentRespVo")
public class PerfEvaluatorObviousCommentRespVo extends PerfEvaluatorObviousComment {

    @ApiModelProperty("头像路径")
    private String userAvatarPath;

}
