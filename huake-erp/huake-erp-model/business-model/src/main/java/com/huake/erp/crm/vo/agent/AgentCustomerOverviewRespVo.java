package com.huake.erp.crm.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Agent 客户全景（≤8KB）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentCustomerOverviewRespVo", description = "AI Agent 客户全景（≤8KB）")
public class AgentCustomerOverviewRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户详情")
    private AgentCustomerDetailRespVo customer;

    @ApiModelProperty("最近联系记录（最多5条）")
    private List<AgentFollowUpRespVo> recentFollowUps;

    @ApiModelProperty("最近报价（最多3条）")
    private List<AgentOrderBriefRespVo> recentQuotations;

    @ApiModelProperty("最近销售（最多3条）")
    private List<AgentOrderBriefRespVo> recentOrders;

    @ApiModelProperty("计数：contacts、followUps、quotations、orders（Integer：全局 long 会序列化为字符串）")
    private Map<String, Integer> counters = new LinkedHashMap<>();

    @ApiModelProperty("提示，如被裁剪的部分与查看完整列表的命令")
    private List<String> hints = new ArrayList<>();
}
