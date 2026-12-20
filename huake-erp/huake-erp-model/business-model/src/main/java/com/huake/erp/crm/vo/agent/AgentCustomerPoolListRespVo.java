package com.huake.erp.crm.vo.agent;

import com.huake.erp.model.base.agent.desens.AgentMask;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * AI Agent 公海客户列表项：只暴露公开字段（GGXM-7458 RQ-09）。
 *
 * <p>公海入口只返回公司名、国家/地区、主营行业与官网；{@code customerId} 仅作为进入详情的定位键保留，
 * 不对外展示。客户编号、成交状态、跟进状态、客户等级、最近联系时间、简称等一律不返回。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentCustomerPoolListRespVo", description = "AI Agent 公海客户列表项（仅公开字段）")
public class AgentCustomerPoolListRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户ID（技术定位键，不展示）")
    private Long customerId;

    @ApiModelProperty("公司名")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String customerName;

    @ApiModelProperty("国家/地区")
    private String countryName;

    @ApiModelProperty("主营行业")
    private List<String> industries;

    @ApiModelProperty("官网（清洗后）")
    @AgentMask(AgentSensitiveType.URL)
    private String website;
}
