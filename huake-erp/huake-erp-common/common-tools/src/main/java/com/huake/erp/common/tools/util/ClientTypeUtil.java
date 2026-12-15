package com.huake.erp.common.tools.util;

import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.ClientTypeEnum;

import javax.servlet.http.HttpServletRequest;

/**
 * 终端请求类型判断工具
 *
 * @author xiaokang
 * @since 2024-01-26
 */
public class ClientTypeUtil {


    /**
     * 获取客户端类型
     *
     * @param request HTTP请求对象
     * @return 客户端类型
     */
    public static String getClientType(HttpServletRequest request) {
        String clientType = request.getHeader(CommonConstants.CLIENT_TYPE);
        if (clientType == null || clientType.isEmpty()) {
            return ClientTypeEnum.web.name();
        }
        return clientType;
    }


    /**
     * 判断请求是否来自移动设备
     *
     * @param request HTTP请求对象
     * @return 如果请求来自移动设备，则返回true；否则返回false
     */
    public static boolean isMobileDevice(HttpServletRequest request) {
        return ClientTypeEnum.mobile.name().equals(getClientType(request));
    }

}
