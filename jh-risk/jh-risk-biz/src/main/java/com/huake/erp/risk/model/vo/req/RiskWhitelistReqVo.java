package com.huake.erp.risk.model.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 风控-例外白名单查询VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskWhitelistReqVo", description = "风控-例外白名单查询VO")
public class RiskWhitelistReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 5521394728104937573L;

    @ApiModelProperty("豁免用户ID")
    private Long userId;

    @ApiModelProperty("受控模块ID，0=全部模块")
    private Long moduleId;

    @ApiModelProperty("状态 0-暂停 1-启用")
    private Integer status;

    @ApiModelProperty("组织ID（服务端从登录上下文注入，前端无需传）")
    private Long orgId;

}
