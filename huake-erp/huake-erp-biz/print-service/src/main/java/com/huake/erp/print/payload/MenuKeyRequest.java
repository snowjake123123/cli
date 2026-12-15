package com.huake.erp.print.payload;

import com.huake.erp.model.base.constants.CommonConstants;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;

/**
 * 给请求补上列表菜单的 MenuKey 请求头：ql-print 代用户取数时没有菜单上下文，
 * 数据权限切面（AccessControl、DataScope）按单据列表菜单的数据范围计算，与用户在列表页看到的一致
 *
 * @author kian
 * @since 2026-11-02
 */
public class MenuKeyRequest extends HttpServletRequestWrapper {

    private final String menuKey;

    /**
     * @param request 原请求
     * @param menuKey 单据列表菜单 ID
     */
    public MenuKeyRequest(HttpServletRequest request, String menuKey) {
        super(request);
        this.menuKey = menuKey;
    }

    @Override
    public String getHeader(String name) {
        if (CommonConstants.MENU_KEY.equalsIgnoreCase(name)) {
            return menuKey;
        }
        return super.getHeader(name);
    }
}
