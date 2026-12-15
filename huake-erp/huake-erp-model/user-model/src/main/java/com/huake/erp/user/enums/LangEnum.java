package com.huake.erp.user.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 语言枚举类型
 *
 * @author heyangyang
 * @since 2025-09-18
 */
@Getter
public enum LangEnum {

    ZH("zh", "中文环境"),
    EN("en", "英文环境");

    private String lang;
    private String description;

    LangEnum(String lang, String description) {
        this.lang = lang;
        this.description = description;
    }

    /**
     * 判断语言是否存在
     *
     * @param lang 语言
     * @return 语言是否存在
     */
    public static boolean existsLang(String lang) {
        return Arrays.stream(LangEnum.values()).anyMatch(langEnum -> langEnum.lang.equals(lang));
    }

    /**
     * 判断语言是否是中文
     *
     * @param lang 语言
     * @return 语言是否是中文
     */
    public static boolean localLanguage(String lang) {
        return LangEnum.ZH.lang.equals(lang);
    }

}
