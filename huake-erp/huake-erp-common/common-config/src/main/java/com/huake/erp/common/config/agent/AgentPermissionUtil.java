package com.huake.erp.common.config.agent;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;

import java.util.List;

/**
 * AI Agent 业务内的细粒度权限判断（页签、字段等），口径与网页 checkPermi 一致
 *
 * @author kian
 * @since 2026-10-22
 */
public final class AgentPermissionUtil {

    /** 全部权限通配 */
    private static final String ALL_PERMISSION = "*:*:*";

    private AgentPermissionUtil() {
    }

    /**
     * 当前用户是否拥有权限码（含全部权限通配）
     *
     * @param permission 权限码；null 视为无权限
     * @return 是否拥有
     */
    public static boolean has(String permission) {
        if (permission == null) {
            return false;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<CurrUserMenuRespVo> menuList = user == null ? null : user.getMenuList();
        return CollUtil.emptyIfNull(menuList).stream()
                .anyMatch(menu -> menu != null
                        && (permission.equals(menu.getPermission()) || ALL_PERMISSION.equals(menu.getPermission())));
    }
}
