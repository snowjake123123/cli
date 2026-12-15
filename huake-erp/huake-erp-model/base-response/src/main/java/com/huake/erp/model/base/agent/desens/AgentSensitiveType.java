package com.huake.erp.model.base.agent.desens;

/**
 * Agent/CLI 渠道敏感字段类型。
 *
 * <p>决定返回脱敏规则与写回占位识别口径；评审稿《敏感数据脱敏与风控接入》第 2.1 节。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public enum AgentSensitiveType {

    /**
     * 电话、手机、座机、分机、传真、即时通讯号码。
     */
    PHONE(true),

    /**
     * 邮箱地址（含发件人、主送、抄送等）。
     */
    EMAIL(true),

    /**
     * 微信、QQ、Skype、Telegram、LinkedIn 等社交账号或链接。
     */
    SOCIAL(true),

    /**
     * 银行卡号。
     */
    BANK_CARD(true),

    /**
     * 银行账号、IBAN、第三方支付账号。
     */
    BANK_ACCOUNT(true),

    /**
     * 详细地址；输出按城市级截断，截断结果不含掩码星号，不做写回占位拒绝。
     */
    ADDRESS(false),

    /**
     * 身份证、护照等证件号码。
     */
    ID_CARD(true),

    /**
     * 护照号码。
     */
    PASSPORT(true),

    /**
     * 纳税人识别号、企业统一社会信用代码等财税标识；保留口径待业务确认，先按证件末位规则处理。
     */
    TAX_NO(true),

    /**
     * 密码、密钥、登录令牌等凭据；查询出口直接不返回。
     */
    CREDENTIAL(false),

    /**
     * 自由文本（备注、跟进内容、邮件正文等）；仅替换其中高置信邮箱、证件号与带标签电话号码。
     */
    TEXT(false),

    /**
     * “类型:号码”分号拼接的联系方式串，如 {@code PHONE:123;WHATSAPP:456}。
     */
    CONTACT_WAYS(true);

    /**
     * 是否可通过结构化掩码形态识别“脱敏占位回填”。
     *
     * <p>地址截断、自由文本不属于可识别占位，避免误伤正常文本与乘号、规格符号、Markdown。</p>
     */
    private final boolean placeholderDetectable;

    AgentSensitiveType(boolean placeholderDetectable) {
        this.placeholderDetectable = placeholderDetectable;
    }

    /**
     * 当前类型是否参与写回占位校验。
     *
     * @return true 表示可识别掩码占位并拒绝作为新值提交
     */
    public boolean isPlaceholderDetectable() {
        return placeholderDetectable;
    }
}
