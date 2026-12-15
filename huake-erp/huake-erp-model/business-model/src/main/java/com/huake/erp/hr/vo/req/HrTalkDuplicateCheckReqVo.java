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
 * 面谈任务防重检查请求（R-03：新增保存前查同员工同场景未完成任务编号）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkDuplicateCheckReqVo", description = "面谈任务防重检查请求")
public class HrTalkDuplicateCheckReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "被面谈人不能为空")
    @ApiModelProperty("被面谈人员工档案id")
    private Long intervieweeId;

    @NotNull(message = "面谈场景不能为空")
    @ApiModelProperty("面谈场景: 1-11")
    private Integer scene;
}
