package com.huake.erp.risk.model.vo.resp;

import com.huake.erp.risk.model.entity.RiskCaptchaRule;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 风控-人机交互验证规则响应VO
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskCaptchaRuleRespVo", description = "风控-人机交互验证规则-响应VO")
public class RiskCaptchaRuleRespVo extends RiskCaptchaRule {

    @Serial
    private static final long serialVersionUID = 1690100400400404004L;

    @ApiModelProperty("模块名称")
    private String moduleName;

    @ApiModelProperty("模块默认日限额")
    private Integer defaultLimit;

    @ApiModelProperty("验证类型描述")
    private String challengeTypeDesc;

}