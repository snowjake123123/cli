package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 钉钉用户绑定请求VO
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
public class SysDingTalkUserBindingReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "钉钉成员快照ID", required = true)
    private Long memberId;

    @ApiModelProperty(value = "久火组织用户ID", required = true)
    private Long userId;

    @ApiModelProperty(value = "绑定来源：1管理员手工 2自动匹配确认", required = true)
    private Integer source;
}
