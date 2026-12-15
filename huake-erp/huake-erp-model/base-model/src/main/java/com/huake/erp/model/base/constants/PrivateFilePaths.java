package com.huake.erp.model.base.constants;

import com.huake.erp.model.base.enums.FileObjTypeEnum;

import java.util.ArrayList;
import java.util.List;

/**
 * 私有文件的路径规则（《文件存储标准》）：拦截通用接口、生成文件地址、SQL 过滤都用这一处。命中任一即私有：
 * <ul>
 *   <li>私有业务的临时目录 {@link #TEMP_ROOT}（在临时目录 temp/ 下，随它一起按保留期清理，不登记 sys_file）；</li>
 *   <li>私有业务的正式目录（{@link FileObjTypeEnum#privateDirs}）；</li>
 *   <li>AI 云记退役的旧目录 {@link #RETIRED_FLASH_NOTE}（未登记的私有对象），旧对象清理完后删掉这一项。</li>
 * </ul>
 *
 * @author kian
 * @since 2026-11-25
 */
public final class PrivateFilePaths {
    /**
     * 私有业务的临时文件根目录：temp/private/{用途}/
     */
    public static final String TEMP_ROOT = "temp/private/";
    private static final String RETIRED_FLASH_NOTE = "flash-note/";

    private PrivateFilePaths() {
    }

    /**
     * 是否私有路径。
     *
     * @param key OSS key
     * @return 是否
     */
    public static boolean isPrivate(String key) {
        String path = objectKey(key);
        return path != null && (path.startsWith(TEMP_ROOT) || path.startsWith(RETIRED_FLASH_NOTE) || FileObjTypeEnum.inPrivateDir(path));
    }

    /** 历史记录里有存成完整地址（https://域名/对象 key）的，先还原成对象 key 再判断。 */
    private static String objectKey(String key) {
        if (key == null) {
            return null;
        }
        int scheme = key.indexOf("://");
        if (scheme < 0) {
            return key.startsWith("/") ? key.substring(1) : key;
        }
        int slash = key.indexOf('/', scheme + 3);
        return slash < 0 ? "" : key.substring(slash + 1);
    }

    /**
     * 同一规则的 SQL LIKE 模式（转义了 _ 和 %，配合 LIKE BINARY 按字面、区分大小写匹配）。
     *
     * @return 模式
     */
    public static List<String> likePatterns() {
        List<String> patterns = new ArrayList<>(List.of(literal(TEMP_ROOT) + "%", literal(RETIRED_FLASH_NOTE) + "%"));
        FileObjTypeEnum.privateDirs().forEach(dir -> patterns.add("%/" + literal(dir) + "/%"));
        return patterns;
    }

    private static String literal(String text) {
        return text.replace("\\", "\\\\").replace("_", "\\_").replace("%", "\\%");
    }
}
