package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 分页请求基类（每页上限 50，由 AgentPageUtil 钳制）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentPageReqVo", description = "AI Agent分页请求")
public class AgentPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("页码，从1开始")
    private Integer pageNum;

    @ApiModelProperty("每页条数，默认20，最大50")
    private Integer pageSize;

    @ApiModelProperty("关键字")
    private String keyword;
}
