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
import java.util.List;

/**
 * AI Agent 产品详情
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentProductDetailRespVo", description = "AI Agent 产品详情")
public class AgentProductDetailRespVo implements Serializable {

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

    @ApiModelProperty("中文规格")
    private String specsCnName;

    @ApiModelProperty("英文规格")
    private String specsEnName;

    @ApiModelProperty("中文型号")
    private String pdCnModel;

    @ApiModelProperty("英文型号")
    private String pdEnModel;

    @ApiModelProperty("分类")
    private String categoryName;

    @ApiModelProperty("品牌")
    private String brandName;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("海关编码")
    private String customsCode;

    @ApiModelProperty("报关中文名")
    private String customsCnName;

    @ApiModelProperty("原产地")
    private String placeOrigin;

    @ApiModelProperty("备注（最多500字）")
    @AgentMask(AgentSensitiveType.TEXT)
    private String remarks;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    private String createTime;

    @ApiModelProperty("货源数量")
    private Integer supplierCount;

    @ApiModelProperty("货源（最多10条）")
    private List<AgentProductSupplierRespVo> suppliers;
}
