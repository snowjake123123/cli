package com.huake.erp.common.tools.exception;

import com.huake.erp.security.model.SecurityUserInfo;
import lombok.Getter;
import lombok.Setter;
import org.springframework.security.core.AuthenticationException;

/**
 * 账号多租户异常
 *
 * @author xiaokang
 * @since 2024-08-24
 */
public class MultipartTenantAccountException extends AuthenticationException {

    @Getter
    @Setter
    private SecurityUserInfo userInfo;

    public MultipartTenantAccountException(SecurityUserInfo userInfo, String msg) {
        super(msg);
        this.userInfo = userInfo;
    }

}
