package com.huake.erp.crm.vo.agent;

import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI Agent 客户检索请求（团队客户 + 公海）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AgentCustomerSearchReqVo", description = "AI Agent 客户检索请求（团队客户 + 公海）")
public class AgentCustomerSearchReqVo extends AgentPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("检索范围：team、pool，默认两者")
    private List<String> scopes;
}
