package com.huake.erp.risk.model.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 风控-使用量模拟操作VO
 * <p>供【使用量查看】页模拟访问/通过人机验证/临时解锁，观察计数、梯次与拦截联动</p>
 *
 * @author workbuddy
 * @since 2026-08-11
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskSimulateReqVo", description = "风控-使用量模拟操作VO")
public class RiskSimulateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7721394728104937577L;

    @ApiModelProperty("用户ID")
    @NotNull(message = "用户不能为空")
    private Long userId;

    @ApiModelProperty("受控模块ID")
    @NotNull(message = "受控模块不能为空")
    private Long moduleId;

    @ApiModelProperty("模拟动作 ACCESS-模拟访问 CAPTCHA-通过人机验证 UNLOCK-临时解锁")
    @NotBlank(message = "模拟动作不能为空")
    private String action;

    @ApiModelProperty("模拟访问次数（ACCESS 时有效，默认 1）")
    private Integer count;

}