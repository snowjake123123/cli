package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈关联对象保存项（新增/编辑任务时提交）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRelationUpsertVo", description = "面谈关联对象保存项")
public class HrTalkRelationUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "关联类型不能为空")
    @ApiModelProperty("关联类型: 1 工作任务 2 工作计划 3 会议记录")
    private Integer relationType;

    @NotNull(message = "关联对象id不能为空")
    @ApiModelProperty("关联对象id")
    private Long relationId;
}
