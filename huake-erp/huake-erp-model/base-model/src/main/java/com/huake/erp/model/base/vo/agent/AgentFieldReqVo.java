package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;
import javax.validation.constraints.NotBlank;

/**
 * AI Agent 写操作字段查询请求（字段清单、选项字段可选值）
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFieldReqVo", description = "AI Agent 写操作字段查询请求")
public class AgentFieldReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "写操作：customer.create、customer.contact.create、customer.followup.create、supplier.create、product.create",
            required = true)
    @NotBlank(message = "action 不能为空")
    private String action;

    @ApiModelProperty("所属档案 ID：customer.followup.create 查联系人时传客户 ID")
    private Long targetId;

    @ApiModelProperty("查可选值的字段键（options 必填）")
    private String key;

    @ApiModelProperty("依赖字段的值，如查省州时传 country")
    private Map<String, String> parents;

    @ApiModelProperty("关键字，为空返回前若干项")
    private String keyword;
}
