package com.huake.erp.mail.ai;

import lombok.Getter;

/**
 * 翻译目标语言（编码与写信页前端一致；编码和名称分别作为变量 targetLanguage、targetLanguageName 传给 jh-ai）
 *
 * @author ai
 * @since 2026-11-15
 */
@Getter
public enum MailAiLanguage {

    /** 英语 */
    EN("en", "英语"),
    /** 简体中文 */
    ZH("zh", "简体中文"),
    /** 繁体中文 */
    ZH_TW("zh-TW", "繁体中文"),
    /** 西班牙语 */
    ES("es", "西班牙语"),
    /** 葡萄牙语 */
    PT("pt", "葡萄牙语"),
    /** 法语 */
    FR("fr", "法语"),
    /** 德语 */
    DE("de", "德语"),
    /** 俄语 */
    RU("ru", "俄语"),
    /** 阿拉伯语 */
    AR("ar", "阿拉伯语"),
    /** 日语 */
    JA("ja", "日语"),
    /** 韩语 */
    KO("ko", "韩语"),
    /** 意大利语 */
    IT("it", "意大利语"),
    /** 土耳其语 */
    TR("tr", "土耳其语"),
    /** 越南语 */
    VI("vi", "越南语"),
    /** 泰语 */
    TH("th", "泰语"),
    /** 印尼语 */
    ID("id", "印尼语"),
    /** 马来语 */
    MS("ms", "马来语"),
    /** 波兰语 */
    PL("pl", "波兰语"),
    /** 荷兰语 */
    NL("nl", "荷兰语"),
    /** 印地语 */
    HI("hi", "印地语");

    private final String code;
    private final String displayName;

    MailAiLanguage(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    /**
     * 按编码查找
     *
     * @param code 编码
     * @return 语言；不支持时为 null
     */
    public static MailAiLanguage of(String code) {
        for (MailAiLanguage value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
