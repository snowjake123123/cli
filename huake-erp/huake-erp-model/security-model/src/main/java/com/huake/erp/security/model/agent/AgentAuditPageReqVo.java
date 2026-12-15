package com.huake.erp.security.model.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI Agent 审计分页请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentAuditPageReqVo", description = "AI Agent 审计分页请求")
public class AgentAuditPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("页码")
    private Integer pageNum;

    @ApiModelProperty("每页条数")
    private Integer pageSize;

    @ApiModelProperty("关键字：模糊匹配目标名称或链路ID")
    private String keyword;

    @ApiModelProperty("Agent名称（多选，表头漏斗）")
    private List<String> agentNameList;

    @ApiModelProperty("操作类型（多选，表头漏斗）QUERY/PREVIEW/WRITE/CONFIRM_REJECTED")
    private List<String> operationList;

    @ApiModelProperty("结果（多选，表头漏斗）SUCCESS/FAIL")
    private List<String> resultList;

    @ApiModelProperty("动作")
    private String action;

    @ApiModelProperty("目标类型")
    private String targetType;

    @ApiModelProperty("开始时间 yyyy-MM-dd HH:mm:ss")
    private String startTime;

    @ApiModelProperty("结束时间 yyyy-MM-dd HH:mm:ss")
    private String endTime;

    @ApiModelProperty("范围：MINE 本人（默认）；TEAM 本人与数据权限内的下级")
    private String scope;

    @ApiModelProperty("人员（多选，仅 TEAM 范围生效，须在数据权限内）")
    private List<Long> userIdList;

    @ApiModelProperty("令牌ID（查看某个令牌的操作记录）")
    private Long tokenId;
}
