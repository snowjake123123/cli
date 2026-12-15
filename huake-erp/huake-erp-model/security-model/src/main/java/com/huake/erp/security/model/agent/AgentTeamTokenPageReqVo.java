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
 * 团队令牌分页请求
 *
 * @author kian
 * @since 2026-11-16
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentTeamTokenPageReqVo", description = "团队令牌分页请求")
public class AgentTeamTokenPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("页码")
    private Integer pageNum;

    @ApiModelProperty("每页条数")
    private Integer pageSize;

    @ApiModelProperty("关键字：人员姓名、令牌名称或前缀")
    private String keyword;

    @ApiModelProperty("人员（多选，须在数据权限内）")
    private List<Long> userIdList;
}
