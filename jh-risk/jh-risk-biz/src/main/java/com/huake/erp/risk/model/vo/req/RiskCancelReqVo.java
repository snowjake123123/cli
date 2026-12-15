package com.huake.erp.risk.model.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 风控-取消事件请求VO
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskCancelReqVo", description = "风控-取消事件请求VO")
public class RiskCancelReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1690500500500505005L;

    @ApiModelProperty("事件ID")
    @NotNull(message = "事件ID不能为空")
    private Long eventId;

    @ApiModelProperty("取消原因(10-200字)")
    private String reason;

}