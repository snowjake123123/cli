package com.huake.erp.model.system.util;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 文件名字符检查与原始存储 Key 的访问地址编码。
 *
 * @author 杨海生
 * @since 2026-11-01
 */
public final class FileStorageNameUtil {

    private FileStorageNameUtil() {
    }

    /**
     * 清理文件名中的控制字符及 Unicode 非字符，空名称使用附件默认名。
     *
     * @param name 原始文件名
     * @return 可用于后续文件名格式化的名称
     */
    public static String cleanName(String name) {
        String cleaned = name == null ? "" : name.replaceAll("[\\p{Cc}\\x{FFFE}\\x{FFFF}]", "");
        return cleaned.isBlank() ? "attachment" : cleaned;
    }

    /**
     * 检查必填名称或 Key 的明确异常，不凭 MIME 片段推测名称损坏。
     *
     * @param value 必填文件名或原始 Key
     * @return 是否为空或含明确异常字符
     */
    public static boolean isAbnormal(String value) {
        return value == null || value.isBlank() || hasInvalidCharacter(value);
    }

    /**
     * 检查明确异常字符；可选后缀或业务别名为空时不需要修复。
     *
     * @param value 待检查的文件字段
     * @return 是否含控制字符、替换字符或 Unicode 非字符
     */
    public static boolean hasInvalidCharacter(String value) {
        return value != null && value.codePoints().anyMatch(code -> Character.isISOControl(code)
                || code == 0xFFFD || code == 0xFFFE || code == 0xFFFF);
    }

    /**
     * 检查 Key 是否不能安全地放入 XML 1.0 批量删除报文。
     *
     * @param key 原始存储 Key
     * @return 是否存在 XML 非法字符
     */
    public static boolean hasInvalidXmlCharacter(String key) {
        return key != null && key.codePoints().anyMatch(code -> code != 9 && code != 10 && code != 13
                && (code < 32 || code >= 0xD800 && code <= 0xDFFF || code == 0xFFFE || code == 0xFFFF));
    }

    /**
     * 将原始 Key 编码成访问 URL；仅用于出参，SDK 请求始终使用原始 Key。
     *
     * @param baseUrl 文件服务外网前缀
     * @param key 原始存储 Key，兼容以相同外网前缀开头的历史记录
     * @return 编码后的访问地址，缺少参数时返回 null
     */
    public static String buildUrl(String baseUrl, String key) {
        if (baseUrl == null || key == null) {
            return null;
        }
        String base = baseUrl.replaceAll("/+$", "");
        String rawKey = key.startsWith(base + "/") ? key.substring(base.length() + 1) : key;
        String encoded = URLEncoder.encode(rawKey, StandardCharsets.UTF_8)
                .replace("+", "%20").replace("%2F", "/").replace("%7E", "~");
        return base + "/" + encoded;
    }
}
