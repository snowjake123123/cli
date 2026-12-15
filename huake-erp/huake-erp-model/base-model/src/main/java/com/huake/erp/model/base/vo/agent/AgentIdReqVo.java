package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent 按 ID 查询/操作请求
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentIdReqVo", description = "AI Agent按ID请求")
public class AgentIdReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "业务对象ID", required = true)
    @NotNull(message = "id 不能为空")
    private Long id;
}
