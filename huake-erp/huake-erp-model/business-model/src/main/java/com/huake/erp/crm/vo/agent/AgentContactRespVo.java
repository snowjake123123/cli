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

/**
 * AI Agent 联系人
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentContactRespVo", description = "AI Agent 联系人")
public class AgentContactRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("联系人ID")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String contactName;

    @ApiModelProperty("职务")
    private String duty;

    @ApiModelProperty("常用邮箱")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String commonMail;

    @ApiModelProperty("其他联系方式，如 PHONE:123; WHATSAPP:456")
    @AgentMask(AgentSensitiveType.CONTACT_WAYS)
    private String contactWays;

    @ApiModelProperty("是否首要联系人")
    private Boolean isDefault;

    @ApiModelProperty("是否启用")
    private Boolean enabled;
}
