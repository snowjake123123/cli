package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author kimi
 * @since 2022-12-06
 */
@Setter
@Getter
public class SysUserDeptParamReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -488890519263246514L;

    @ApiModelProperty("用户id")
    private Long userId;
    
    @ApiModelProperty("部门id")
    private Long deptId;
}
