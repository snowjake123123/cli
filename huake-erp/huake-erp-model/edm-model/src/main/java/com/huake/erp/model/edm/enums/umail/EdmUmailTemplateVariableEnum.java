package com.huake.erp.model.edm.enums.umail;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * UMail模板变量枚举
 * <p>
 * 用于邮件模板中的变量占位符，系统发送时自动替换为对应收件人的真实信息。
 * 例如："亲爱的#收件人昵称#，您的专属优惠已到账"
 * </p>
 *
 * @author 杨海生
 * @since 2026-03-31
 */
@Getter
@AllArgsConstructor
public enum EdmUmailTemplateVariableEnum {

    /** 收件人昵称 */
    RECIPIENT_NICKNAME("收件人昵称", "Recipient Nickname", "recipientNickname", "VAR1", "name"),
    /** 收件人职务 */
    RECIPIENT_TITLE("收件人职务", "Recipient Position", "recipientTitle", "VAR2", "duty"),
    /** 收件人公司名称 */
    RECIPIENT_COMPANY_NAME("收件人公司名称", "Recipient Company Name", "recipientCompanyName", "VAR3", "dataName"),
    /** 发件人昵称 */
    SENDER_NICKNAME("发件人昵称", "Sender Nickname", "senderNickname", "VAR4", "senderName");

    /** 变量中文名称（前端展示） */
    private final String name;

    /** 变量英文名称（英文模板展示） */
    private final String englishName;

    /** 变量英文编码（前端传入的业务编码） */
    private final String code;

    /** UMail接口变量编码（var1~var10） */
    private final String umailVar;

    /** 收件人/发件人字段名，用于从快照中取值 */
    private final String fieldName;

    /**
     * 获取变量占位符，如 #recipientNickname#
     */
    public String getPlaceholder() {
        return "#" + code + "#";
    }

    /**
     * 获取变量全部别名名称
     */
    public List<String> getAliasNames() {
        Set<String> aliasNameSet = new LinkedHashSet<>();
        addAliasName(aliasNameSet, name);
        addAliasName(aliasNameSet, englishName);
        addAliasName(aliasNameSet, code);
        return new ArrayList<>(aliasNameSet);
    }

    /**
     * 获取变量全部占位符别名
     */
    public List<String> getPlaceholderAliases() {
        List<String> placeholderList = new ArrayList<>();
        for (String aliasName : getAliasNames()) {
            placeholderList.add("#" + aliasName + "#");
        }
        return placeholderList;
    }

    /**
     * 根据code查找枚举
     */
    public static EdmUmailTemplateVariableEnum getByCode(String code) {
        if (code == null) {
            return null;
        }
        String normalizedCode = code.trim();
        for (EdmUmailTemplateVariableEnum e : values()) {
            if (e.getCode().equalsIgnoreCase(normalizedCode)) {
                return e;
            }
        }
        return null;
    }

    /**
     * 扫描文本中命中的模板变量
     */
    public static List<EdmUmailTemplateVariableEnum> collectMatchedVariables(String text) {
        List<EdmUmailTemplateVariableEnum> matchedVariables = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return matchedVariables;
        }
        for (EdmUmailTemplateVariableEnum templateVariableEnum : values()) {
            if (templateVariableEnum.containsPlaceholder(text)) {
                matchedVariables.add(templateVariableEnum);
            }
        }
        return matchedVariables;
    }

    /**
     * 替换模板内容中的所有变量占位符
     *
     * @param content          模板内容
     * @param recipientNickname 收件人昵称
     * @param recipientTitle    收件人职务
     * @param recipientCompany  收件人公司名称
     * @param senderNickname    发件人昵称
     * @return 替换后的内容
     */
    public static String replaceAll(String content,
                                    String recipientNickname,
                                    String recipientTitle,
                                    String recipientCompany,
                                    String senderNickname) {
        if (content == null) {
            return null;
        }
        content = replaceAliases(content, RECIPIENT_NICKNAME.getPlaceholderAliases(), defaultEmpty(recipientNickname));
        content = replaceAliases(content, RECIPIENT_TITLE.getPlaceholderAliases(), defaultEmpty(recipientTitle));
        content = replaceAliases(content, RECIPIENT_COMPANY_NAME.getPlaceholderAliases(), defaultEmpty(recipientCompany));
        content = replaceAliases(content, SENDER_NICKNAME.getPlaceholderAliases(), defaultEmpty(senderNickname));
        return content;
    }

    /**
     * 根据业务编码获取UMail变量编码
     */
    public static String getUmailVarByCode(String code) {
        EdmUmailTemplateVariableEnum e = getByCode(code);
        return e != null ? e.getUmailVar() : null;
    }

    /**
     * 根据业务编码获取收件人字段名
     */
    public static String getFieldNameByCode(String code) {
        EdmUmailTemplateVariableEnum e = getByCode(code);
        return e != null ? e.getFieldName() : null;
    }

    private boolean containsPlaceholder(String text) {
        for (String placeholder : getPlaceholderAliases()) {
            if (text.contains(placeholder)) {
                return true;
            }
        }
        return false;
    }

    private static String replaceAliases(String content, List<String> placeholders, String replacement) {
        String result = content;
        for (String placeholder : placeholders) {
            result = result.replace(placeholder, replacement);
        }
        return result;
    }

    private void addAliasName(Set<String> aliasNameSet, String aliasName) {
        if (aliasName != null && !aliasName.isBlank()) {
            aliasNameSet.add(aliasName.trim());
        }
    }

    private static String defaultEmpty(String value) {
        return value == null ? "" : value;
    }
}
