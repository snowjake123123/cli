package com.huake.erp.crm.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 联系记录选项请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFollowUpOptionReqVo", description = "AI Agent 联系记录选项请求")
public class AgentFollowUpOptionReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("跟进方式，传入时只返回该方式下的联系方式")
    private Long followUpModeId;
}
