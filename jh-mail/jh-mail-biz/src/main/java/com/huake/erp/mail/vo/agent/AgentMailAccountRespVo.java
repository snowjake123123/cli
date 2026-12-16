package com.huake.erp.mail.vo.agent;

import com.huake.erp.model.base.agent.desens.AgentMask;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 邮箱账号
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentMailAccountRespVo", description = "AI Agent 邮箱账号")
public class AgentMailAccountRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("邮箱账号ID")
    private Long accountId;

    @ApiModelProperty("邮箱地址")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String address;

    @ApiModelProperty("显示名")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String nickname;

    @ApiModelProperty("账号类型")
    private Integer accountType;

    @ApiModelProperty("是否启用")
    private Boolean enabled;
}
