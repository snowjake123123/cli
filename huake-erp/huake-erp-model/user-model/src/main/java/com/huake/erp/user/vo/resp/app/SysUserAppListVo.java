package com.huake.erp.user.vo.resp.app;

import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * app端数据返回
 *
 * @author heyangyang
 * @since 2025-01-07
 */
@Getter
@Setter
public class SysUserAppListVo extends SysUserListVo {

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("用户名")
    private String userName;

    @ApiModelProperty("工作邮箱")
    private String userEmail;

}
