package com.huake.erp.risk.model.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 风控-人机交互验证规则保存VO
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskCaptchaRuleSaveVo", description = "风控-人机交互验证规则-保存VO")
public class RiskCaptchaRuleSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1690100300300303003L;

    @ApiModelProperty("验证规则ID(修改时必填)")
    private Long ruleId;

    @ApiModelProperty("受控模块ID(新增时必填)")
    @NotNull(message = "受控模块不能为空")
    private Long moduleId;

    @ApiModelProperty("统计窗口期(秒)")
    @NotNull(message = "窗口期不能为空")
    @Min(value = 10, message = "窗口期不能小于 10 秒")
    private Integer windowSeconds;

    @ApiModelProperty("窗口期内触发阈值(次)")
    @NotNull(message = "触发阈值不能为空")
    @Min(value = 1, message = "触发阈值不能小于 1")
    private Integer thresholdCount;

    @ApiModelProperty("验证类型 SLIDER-滑块 IMAGE-图片验证码")
    @NotBlank(message = "验证类型不能为空")
    private String challengeType;

    @ApiModelProperty("启用状态 0-停用 1-启用")
    private Integer enabled;

    @ApiModelProperty("备注")
    private String remarks;

}