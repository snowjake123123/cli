package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Set;


/**
 * 租户恢复密码
 *
 * @author xiaokang
 * @since 2025-07-24
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
public class SysTenantResetPwdVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6596263710500783381L;

    @ApiModelProperty("密码")
    @NotNull(message = "{NotNull.SysTenantResetPwdVo.password}")
    private String password;

    @ApiModelProperty("用户id集合")
    @NotEmpty(message = "{NotEmpty.SysTenantResetPwdVo.userIds}")
    private Set<Long> userIds;

}
