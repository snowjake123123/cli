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
 * 面谈任务取消请求
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkCancelReqVo", description = "面谈任务取消请求")
public class HrTalkCancelReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "任务id不能为空")
    @ApiModelProperty("面谈任务id")
    private Long id;

    @NotBlank(message = "取消原因不能为空")
    @Size(max = 200, message = "取消原因长度不能超过200")
    @ApiModelProperty("取消原因(必填)")
    private String cancelReason;
}
