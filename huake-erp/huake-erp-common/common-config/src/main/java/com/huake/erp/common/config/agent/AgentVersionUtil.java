package com.huake.erp.common.config.agent;

import cn.hutool.core.text.CharSequenceUtil;

/**
 * CLI 版本比较工具（主.次.修订，忽略预发布后缀）
 *
 * @author kian
 * @since 2026-10-20
 */
public final class AgentVersionUtil {

    private AgentVersionUtil() {
    }

    /**
     * 版本是否低于最低要求；任一为空或无法解析时视为不低于（不阻断）
     *
     * @param version    客户端版本
     * @param minVersion 最低版本
     * @return 是否过低
     */
    public static boolean isLower(String version, String minVersion) {
        if (CharSequenceUtil.isBlank(version) || CharSequenceUtil.isBlank(minVersion)) {
            return false;
        }
        int[] current = parse(version);
        int[] min = parse(minVersion);
        if (current == null || min == null) {
            return false;
        }
        for (int i = 0; i < 3; i++) {
            if (current[i] != min[i]) {
                return current[i] < min[i];
            }
        }
        return false;
    }

    /**
     * 解析版本号
     *
     * @param version 版本，如 v1.2.3 或 1.2.3-beta
     * @return 三段数字，失败返回 null
     */
    private static int[] parse(String version) {
        String core = version.trim();
        if (core.startsWith("v") || core.startsWith("V")) {
            core = core.substring(1);
        }
        int dash = core.indexOf('-');
        if (dash >= 0) {
            core = core.substring(0, dash);
        }
        String[] parts = core.split("\\.");
        int[] result = new int[3];
        try {
            for (int i = 0; i < 3 && i < parts.length; i++) {
                result[i] = Integer.parseInt(parts[i]);
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return result;
    }
}
