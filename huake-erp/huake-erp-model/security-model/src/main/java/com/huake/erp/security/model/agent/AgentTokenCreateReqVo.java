package com.huake.erp.security.model.agent;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 令牌生成请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentTokenCreateReqVo", description = "AI Agent 令牌生成请求")
public class AgentTokenCreateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "令牌名称，如 MacBook-Claude", required = true)
    @NotBlank(message = "令牌名称不能为空")
    @Size(max = 50, message = "令牌名称最多50个字符")
    private String tokenName;

    @ApiModelProperty("有效天数：30/90/180/365，0 表示永不过期")
    @Min(value = 0, message = "有效天数不能小于0")
    @Max(value = 3650, message = "有效天数不能超过3650")
    private Integer expireDays;
}
