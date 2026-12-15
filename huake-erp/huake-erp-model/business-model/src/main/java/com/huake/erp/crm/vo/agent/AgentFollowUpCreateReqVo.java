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
 * AI Agent 新增联系记录请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentFollowUpCreateReqVo", description = "AI Agent 新增联系记录请求")
public class AgentFollowUpCreateReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "客户ID", required = true)
    @NotNull(message = "customerId 不能为空")
    private Long customerId;

    @ApiModelProperty("联系人ID（jiufire customer contacts；也可用 fields.contact 传姓名或 ID）")
    private Long contactId;

    @ApiModelProperty("跟进方式（jiufire customer followup options；也可用 fields.followUpMode）")
    private Long followUpModeId;

    @ApiModelProperty("联系方式（jiufire customer followup options --mode；也可用 fields.contactType）")
    private Long contactTypeId;

    @ApiModelProperty("联系号码/账号")
    @AgentMask(AgentSensitiveType.PHONE)
    private String contactNum;

    @ApiModelProperty("跟进内容")
    private String content;

    @ApiModelProperty("主题")
    private String recordTheme;

    @ApiModelProperty("字段：键为 jiufire meta fields customer.followup.create 列出的 key，值为文本（选项字段可传名称或编码）")
    private Map<String, String> fields;
}
