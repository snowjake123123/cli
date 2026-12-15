package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 风控-人机交互验证规则表(RiskCaptchaRule)实体类
 * <p>按受控模块维度配置：窗口期内触发阈值即返回 challengeRequired，前端按 challengeType 弹窗</p>
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_captcha_rule")
@ApiModel(value = "RiskCaptchaRule", description = "风控-人机交互验证规则-实体类")
public class RiskCaptchaRule extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1690100100100101001L;

    /**
     * 验证规则ID
     */
    @ApiModelProperty("验证规则ID")
    @TableId
    @NotNull(message = "验证规则ID不能为空", groups = {UpdateGroup.class})
    private Long ruleId;

    /**
     * 受控模块ID（一模块唯一）
     */
    @ApiModelProperty("受控模块ID")
    @NotNull(message = "受控模块不能为空")
    private Long moduleId;

    /**
     * 统计窗口期（秒）
     */
    @ApiModelProperty("统计窗口期(秒)")
    @NotNull(message = "窗口期不能为空")
    @Min(value = 10, message = "窗口期不能小于 10 秒")
    private Integer windowSeconds;

    /**
     * 窗口期内触发阈值（次）
     */
    @ApiModelProperty("窗口期内触发阈值(次)")
    @NotNull(message = "触发阈值不能为空")
    @Min(value = 1, message = "触发阈值不能小于 1")
    private Integer thresholdCount;

    /**
     * 验证类型 SLIDER-滑块 IMAGE-图片验证码
     */
    @ApiModelProperty("验证类型 SLIDER-滑块 IMAGE-图片验证码")
    @NotBlank(message = "验证类型不能为空")
    private String challengeType;

    /**
     * 启用状态 0-停用 1-启用
     */
    @ApiModelProperty("启用状态 0-停用 1-启用")
    private Integer enabled;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}