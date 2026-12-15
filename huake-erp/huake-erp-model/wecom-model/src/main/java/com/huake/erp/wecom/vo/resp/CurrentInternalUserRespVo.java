package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 当前ERP登录用户的企微员工匹配与绑定状态。
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Data
public class CurrentInternalUserRespVo {

    /**
     * 当前ERP组织对应的企微组织绑定ID；未完成企微回调验证时为空。
     */
    @ApiModelProperty("当前ERP组织对应的企微组织绑定ID")
    private Long orgBindId;
    /**
     * 当前ERP组织的企微组织绑定是否已激活。
     */
    @ApiModelProperty("企微组织绑定是否已激活")
    private Boolean orgBindActive;
    /**
     * 当前ERP用户是否已被管理员手工匹配企微内部员工。
     */
    @ApiModelProperty("是否已手工匹配企微内部员工")
    private Boolean matched;
    /**
     * 当前ERP用户是否已完成企微身份绑定。
     */
    @ApiModelProperty("是否已完成企微身份绑定")
    private Boolean bound;
    /**
     * 是否可直接发起企微敏感信息授权和身份绑定流程。
     */
    @ApiModelProperty("是否可直接发起企微身份绑定")
    private Boolean canStartBind;
    /**
     * 已手工匹配的企微内部员工；尚未匹配时为空。
     */
    @ApiModelProperty("已手工匹配的企微内部员工")
    private InternalUserRespVo internalUser;
}
