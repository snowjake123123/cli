package com.huake.erp.crm.vo.agent;

import com.huake.erp.model.base.vo.agent.AgentPageReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import javax.validation.constraints.NotNull;

/**
 * AI Agent 跟进记录分页请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "AgentFollowUpPageReqVo", description = "AI Agent 跟进记录分页请求")
public class AgentFollowUpPageReqVo extends AgentPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "客户ID", required = true)
    @NotNull(message = "customerId 不能为空")
    private Long customerId;

    @ApiModelProperty("记录类型：0全部（会把未读邮件标为已读，与ERP页面一致）1邮件 2联系记录（默认）3指导建议 4线索跟进")
    private Integer recordType;
}
