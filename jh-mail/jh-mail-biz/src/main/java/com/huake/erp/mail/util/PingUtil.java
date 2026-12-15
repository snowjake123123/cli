package com.huake.erp.mail.util;

import cn.hutool.core.net.NetUtil;

import java.net.InetAddress;

public class PingUtil extends NetUtil {

    /**
     * 检测超时时间
     */
    private static final int DEFAULT_TIMEOUT = 2000;

    /**
     * 检测IP地址是否能ping通
     *
     * @param ip IP地址
     * @return 是否ping通
     */
    public static boolean ping(String ip) {
        try {
            return InetAddress.getByName(ip).isReachable(DEFAULT_TIMEOUT); // 当返回值是true时，说明host是可用的，false则不可。
        } catch (Exception ex) {
            return false;
        }
    }
}
