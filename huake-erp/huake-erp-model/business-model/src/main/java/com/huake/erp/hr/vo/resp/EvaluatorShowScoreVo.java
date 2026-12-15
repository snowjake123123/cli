package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 是否显示分数数据判断
 *
 * @author heyangyang
 * @since 2024-08-24
 */
@Getter
@Setter
@ApiModel(description = "是否显示分数数据判断", value = "EvaluatorShowScoreVo")
public class EvaluatorShowScoreVo implements Serializable {

    @ApiModelProperty("用户id 只要是当前用户的节点分数都可以查看")
    private Long userId;

    @ApiModelProperty("是否允许查看分数 否的情况下 非本人的(含之前的信息)都不能看")
    private Boolean allowViewScore;

}
