package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 签到查询的服务端用户权限上下文，DataScope使用继承的params，所有权限字段由服务端重置。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
public class HrAttSignInScopeReqVo extends PageVO {

    @JsonIgnore
    @ApiModelProperty(value = "是否仅本人，由服务端确定", hidden = true)
    private Boolean onlySelf;

}
