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
import java.util.Map;

import javax.validation.constraints.NotNull;

/**
 * AI Agent 新增联系人请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentContactCreateReqVo", description = "AI Agent 新增联系人请求")
public class AgentContactCreateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "客户ID", required = true)
    @NotNull(message = "customerId 不能为空")
    private Long customerId;

    @ApiModelProperty("联系人姓名（也可放在 fields.contactName）")
    private String contactName;

    @ApiModelProperty("邮箱")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String commonMail;

    @ApiModelProperty("电话")
    @AgentMask(AgentSensitiveType.PHONE)
    private String phone;

    @ApiModelProperty("WhatsApp")
    @AgentMask(AgentSensitiveType.PHONE)
    private String whatsapp;

    @ApiModelProperty("职务")
    private String duty;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("字段：键为 jiufire meta fields 列出的 key，值为文本（选项字段可传名称或编码）")
    private Map<String, String> fields;
}
