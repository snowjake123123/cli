package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈任务签字/驳回请求
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkSignReqVo", description = "面谈任务签字/驳回请求")
public class HrTalkSignReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "任务id不能为空")
    @ApiModelProperty("面谈任务id")
    private Long id;

    @NotNull(message = "操作类型不能为空")
    @ApiModelProperty("操作类型: 2 签字 3 驳回")
    private Integer actionType;

    @Size(max = 200, message = "驳回原因长度不能超过200")
    @ApiModelProperty("驳回原因(驳回时必填)")
    private String rejectReason;
}
