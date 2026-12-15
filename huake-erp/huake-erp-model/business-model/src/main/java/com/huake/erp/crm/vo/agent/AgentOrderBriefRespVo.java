package com.huake.erp.crm.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * AI Agent 单据摘要（报价/销售）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentOrderBriefRespVo", description = "AI Agent 单据摘要（报价/销售）")
public class AgentOrderBriefRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("单据ID")
    private Long id;

    @ApiModelProperty("单据编号")
    private String code;

    @ApiModelProperty("金额")
    private BigDecimal amount;

    @ApiModelProperty("币别")
    private String currency;

    @ApiModelProperty("单据状态")
    private Integer status;

    @ApiModelProperty("单据日期")
    private String date;
}
