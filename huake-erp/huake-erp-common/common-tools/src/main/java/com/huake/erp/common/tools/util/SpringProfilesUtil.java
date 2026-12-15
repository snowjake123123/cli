package com.huake.erp.common.tools.util;

import cn.hutool.extra.spring.SpringUtil;

/**
 * 配置文件工具类
 *
 * @author xiaokang
 * @since 2024-11-21
 */
public final class SpringProfilesUtil {

    private SpringProfilesUtil() {
    }


    /**
     * 判断当前环境是否是生产环境
     */
    public static boolean isProd() {
        return SpringUtil.getActiveProfile().equalsIgnoreCase("prod");
    }

}



