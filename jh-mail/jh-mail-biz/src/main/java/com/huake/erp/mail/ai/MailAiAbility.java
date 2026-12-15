package com.huake.erp.mail.ai;

import lombok.Getter;

/**
 * 写信页 AI 能力与 jh-ai 场景 Key 名称（jh.ai.keys 里的键）的对应
 *
 * @author ai
 * @since 2026-11-15
 */
@Getter
public enum MailAiAbility {

    /** 润色 */
    POLISH("polish", "mail-polish"),
    /** 翻译 */
    TRANSLATE("translate", "mail-translate"),
    /** 智能建议（评测后启用） */
    SUGGEST("suggest", "mail-suggest");

    private final String code;
    private final String sceneKey;

    MailAiAbility(String code, String sceneKey) {
        this.code = code;
        this.sceneKey = sceneKey;
    }

    /**
     * 按能力编码查找
     *
     * @param code 编码
     * @return 能力；不认识时为 null
     */
    public static MailAiAbility of(String code) {
        for (MailAiAbility value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        return null;
    }
}
