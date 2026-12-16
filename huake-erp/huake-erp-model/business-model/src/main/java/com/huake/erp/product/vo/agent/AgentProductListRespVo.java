package com.huake.erp.product.vo.agent;

import com.huake.erp.model.base.agent.desens.AgentMask;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 产品列表项
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentProductListRespVo", description = "AI Agent 产品列表项")
public class AgentProductListRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品编号")
    private String pdCode;

    @ApiModelProperty("中文名称")
    @AgentMask(AgentSensitiveType.TEXT)
    private String pdCnName;

    @ApiModelProperty("英文名称")
    @AgentMask(AgentSensitiveType.TEXT)
    private String pdEnName;

    @ApiModelProperty("规格")
    private String specsCnName;

    @ApiModelProperty("型号")
    private String pdCnModel;

    @ApiModelProperty("分类")
    private String categoryNames;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("创建时间")
    private String createTime;
}
