package com.huake.erp.bp.vo.agent;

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
 * AI Agent 供货商联系人
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentSupplierContactRespVo", description = "AI Agent 供货商联系人")
public class AgentSupplierContactRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("联系人ID")
    private Long contactId;

    @ApiModelProperty("姓名")
    @AgentMask(AgentSensitiveType.DISPLAY_NAME)
    private String contactName;

    @ApiModelProperty("职务")
    private String duty;

    @ApiModelProperty("邮箱")
    @AgentMask(AgentSensitiveType.EMAIL)
    private String commonMail;

    @ApiModelProperty("其他联系方式")
    @AgentMask(AgentSensitiveType.CONTACT_WAYS)
    private String contactWays;
}
