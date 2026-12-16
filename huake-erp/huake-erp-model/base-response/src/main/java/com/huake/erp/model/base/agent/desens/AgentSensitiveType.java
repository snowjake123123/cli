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
     * 收付款资料：开户行、支行、联行号、SWIFT/BIC、收款链接与二维码；整体隐藏。
     */
    PAYMENT_INFO(true),

    /**
     * 详细地址；企业地址输出按城市级截断，个人住址整体隐藏。
     */
    ADDRESS(true),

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
     * 出生日期等个人隐私日期；整体隐藏。
     */
    BIRTH_DATE(true),

    /**
     * 密码、密钥、登录令牌等凭据；查询出口直接不返回。
     */
    CREDENTIAL(false),

    /**
     * 自由文本（备注、跟进内容、标题等）；按高置信规则替换联系方式、社交、收付款与地址片段。
     */
    TEXT(false),

    /**
     * 邮件正文：先识别并整段隐藏引用与签名，再按自由文本规则清洗；截断前必须先脱敏。
     */
    MAIL_BODY(false),

    /**
     * 显示名（发件人、邮箱昵称）：名称保留，混入的电话、邮箱与证件号脱敏。
     */
    DISPLAY_NAME(false),

    /**
     * 附件文件名：保留文件名主体，混入的电话、邮箱与证件号脱敏。
     */
    FILE_NAME(false),

    /**
     * 官网地址：保留域名与路径，去除可能携带个人信息的查询参数。
     */
    URL(false),

    /**
     * “类型:号码”分号拼接的联系方式串，如 {@code PHONE:123;WHATSAPP:456}。
     */
    CONTACT_WAYS(true);

    /**
     * 是否可通过结构化掩码形态识别“脱敏占位回填”。
     *
     * <p>自由文本、邮件正文、官网与显示名不属于可识别占位，避免误伤正常文本与乘号、规格符号、Markdown；
     * 地址只识别整体隐藏占位，不识别城市级截断结果，避免拒绝正常城市名。</p>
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
