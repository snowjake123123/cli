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
 * 面谈任务状态流转操作请求（开始/完成/提交签字确认共用）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkActionReqVo", description = "面谈任务状态流转操作请求")
public class HrTalkActionReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "任务id不能为空")
    @ApiModelProperty("面谈任务id")
    private Long id;
}
