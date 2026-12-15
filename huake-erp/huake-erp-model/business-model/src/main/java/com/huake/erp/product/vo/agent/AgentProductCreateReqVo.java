package com.huake.erp.product.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * AI Agent 新建产品请求（简化建档）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentProductCreateReqVo", description = "AI Agent 新建产品请求（简化建档）")
public class AgentProductCreateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("中文名称（也可放在 fields.pdCnName）")
    private String pdCnName;

    @ApiModelProperty("中文规格（也可放在 fields.specsCnName）")
    private String specsCnName;

    @ApiModelProperty("中文型号（也可放在 fields.pdCnModel）")
    private String pdCnModel;

    @ApiModelProperty("计量单位中文名，如 个、件、套")
    private String meterUnitName;

    @ApiModelProperty("计量单位英文名（已不使用，计量单位按 meterUnitName 匹配业务资料）")
    private String meterUnitEnName;

    @ApiModelProperty("产品分类ID")
    private List<Long> categoryIds;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("字段：键为 jiufire meta fields product.create 列出的 key，值为文本（选项字段可传名称或编码）")
    private Map<String, String> fields;
}
