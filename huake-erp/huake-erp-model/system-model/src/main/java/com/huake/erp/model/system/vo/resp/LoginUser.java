package com.huake.erp.model.system.vo.resp;

import com.huake.erp.user.entity.SysUser;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Set;


/**
 * @author xiaokang
 * @since 2022-11-24
 */
@Getter
@Setter
@ToString
public class LoginUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 权限列表.
     */
    private Set<String> permissions;

    /**
     * 角色列表.
     */
    private Set<String> roles;

    /**
     * 用户信息.
     */
    private SysUser sysUser;

}
