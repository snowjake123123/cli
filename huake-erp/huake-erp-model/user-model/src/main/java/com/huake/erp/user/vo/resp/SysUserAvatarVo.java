package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 用户以及头像信息
 *
 * @author heyangyang
 * @since 2024-04-11
 */
@Getter
@Setter
@ToString
public class SysUserAvatarVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -787283196178841531L;

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("用户真实姓名")
    private String realName;

    @ApiModelProperty("头像id")
    private Long accountAvatarId;

    @ApiModelProperty("头像url")
    private String accountAvatarPath;

}
