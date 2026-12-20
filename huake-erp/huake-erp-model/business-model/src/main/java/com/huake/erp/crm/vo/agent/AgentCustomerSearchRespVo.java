package com.huake.erp.crm.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * AI Agent 客户合并检索结果：团队客户与公海客户分两个结果集（GGXM-7458 RQ-09）。
 *
 * <p>团队/私海条目保持原有列表结构（{@link AgentCustomerListRespVo}）；公海条目只含公开字段
 * （{@link AgentCustomerPoolListRespVo}：客户 ID + 公司名/国家/行业/官网）。两个结果集内的条目都带
 * {@code customerId}，列表额度按 ID 去重计量。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentCustomerSearchRespVo", description = "AI Agent 客户合并检索结果（团队 + 公海）")
public class AgentCustomerSearchRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("团队/私海条目（结构与客户列表一致）")
    private List<AgentCustomerListRespVo> team = new ArrayList<>();

    @ApiModelProperty("公海条目（仅公开字段）")
    private List<AgentCustomerPoolListRespVo> pool = new ArrayList<>();

    @ApiModelProperty("团队条目总数")
    private int teamTotal;

    @ApiModelProperty("公海条目总数")
    private int poolTotal;

    @ApiModelProperty("两类合计总条数")
    private int total;

    @ApiModelProperty("页码")
    private int pageNum;

    @ApiModelProperty("每页条数")
    private int pageSize;

    @ApiModelProperty("是否还有下一页")
    private boolean hasMore;
}
