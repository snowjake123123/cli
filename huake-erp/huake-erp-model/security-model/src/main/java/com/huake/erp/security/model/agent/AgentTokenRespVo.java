package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 令牌列表项
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentTokenRespVo", description = "AI Agent 令牌列表项")
public class AgentTokenRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("令牌ID")
    private Long id;

    @ApiModelProperty("令牌名称")
    private String tokenName;

    @ApiModelProperty("令牌前缀")
    private String tokenPrefix;

    @ApiModelProperty("状态 1有效 0已销毁")
    private Integer status;

    @ApiModelProperty("过期时间，空表示永不过期")
    private String expireTime;

    @ApiModelProperty("在当前组织的最后使用时间，当前组织未使用过为空")
    private String lastUsedTime;

    @ApiModelProperty("创建时间")
    private String createTime;

    @ApiModelProperty("是否已过期")
    private Boolean expired;

    @ApiModelProperty("是否可查看明文")
    private Boolean viewable;

    @ApiModelProperty("令牌所属人员（团队令牌）")
    private Long userId;

    @ApiModelProperty("令牌所属人员姓名（团队令牌）")
    private String userName;
}
