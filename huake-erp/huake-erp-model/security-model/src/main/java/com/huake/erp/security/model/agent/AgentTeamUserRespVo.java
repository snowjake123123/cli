package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 团队人员（数据权限内、有过令牌的人员）
 *
 * @author kian
 * @since 2026-11-16
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentTeamUserRespVo", description = "团队人员")
public class AgentTeamUserRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("姓名")
    private String userName;
}
