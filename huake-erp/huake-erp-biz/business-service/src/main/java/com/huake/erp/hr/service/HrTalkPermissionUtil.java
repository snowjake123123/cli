package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.security.model.SecurityUserInfo;

/**
 * 面谈模块按钮权限校验。
 */
final class HrTalkPermissionUtil {

    private HrTalkPermissionUtil() {
    }

    static boolean hasPermission(String permission) {
        SecurityUserInfo securityUser = SecurityUtil.getUser();
        return securityUser != null && CollUtil.isNotEmpty(securityUser.getAuthorities())
                && securityUser.getAuthorities().stream().anyMatch(authority ->
                permission.equals(authority.getAuthority()) || "*:*:*".equals(authority.getAuthority()));
    }

    static void check(String permission, ErrorCodeModel errorCode) {
        if (!hasPermission(permission)) {
            throw new ServiceException(errorCode);
        }
    }
}
