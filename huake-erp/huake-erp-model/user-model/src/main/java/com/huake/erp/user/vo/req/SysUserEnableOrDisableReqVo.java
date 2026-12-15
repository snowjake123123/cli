package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户启停请求，禁用时可明确选择同步关联员工离职。
 *
 * @author lwk
 * @since 2026-11-10
 */
@Getter
@Setter
@ApiModel("用户启用禁用请求")
public class SysUserEnableOrDisableReqVo extends EnableOrDisableReqVo {

    /**
     * 是否同步关联员工离职；仅禁用时生效，未传或false仅修改用户状态。
     */
    @ApiModelProperty(value = "禁用时是否同步关联员工离职，默认false", example = "false")
    private Boolean syncEmployeeResign = false;
}
