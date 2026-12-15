package com.huake.erp.common.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 导入时通用的文本规则：名称比对键、备注类文本的追加。客户导入、产品导入共用。
 *
 * @author kian
 * @since 2026-11-30
 */
public final class ImportText {

    private ImportText() {
    }

    /**
     * 名称比对键：去首尾空格、全角转半角、统一小写，与数据库排序规则（utf8mb4_0900_ai_ci）的判等保持一致。
     * 数据库按名称能查出「XX(中山)」，程序里精确比对「XX（中山）」却对不上，比对前都要先转成这个键。
     *
     * @param text 名称
     * @return 比对键，空白返回空串
     */
    public static String matchKey(String text) {
        return text == null ? "" : Normalizer.normalize(text.strip(), Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }

    /**
     * 导入内容追加到原内容后面（换行分隔）；原内容已包含本次内容时不重复追加；追加部分超出长度上限时截断，原内容不截断。
     *
     * @param dbText     原内容
     * @param importText 本次导入的内容
     * @param maxLength  长度上限
     * @return 追加后的内容
     */
    public static String append(String dbText, String importText, int maxLength) {
        if (CharSequenceUtil.isBlank(importText)) {
            return dbText;
        }
        if (CharSequenceUtil.isBlank(dbText)) {
            return CharSequenceUtil.sub(importText, 0, maxLength);
        }
        if (dbText.contains(importText) || dbText.length() + 1 >= maxLength) {
            return dbText;
        }
        return CharSequenceUtil.sub(dbText + StrPool.LF + importText, 0, maxLength);
    }
}
