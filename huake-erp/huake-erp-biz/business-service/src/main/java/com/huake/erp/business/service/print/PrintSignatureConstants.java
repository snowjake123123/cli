package com.huake.erp.business.service.print;

/**
 * 打印签章及logo占位符
 *
 * @author xiaokang
 * @since 2024-06-17
 */
public class PrintSignatureConstants {

    /**
     * 页眉logo占位符
     */
    public static final String HEADER_LOGO = "HEADER_LOGO";

    /**
     * 合同专用章占位符
     */
    public static final String CONTRACTUAL_OFFICIAL_SEAL = "CONTRACTUAL_OFFICIAL_SEAL";

    /**
     * 公司签章占位符
     */
    public static final String COMPANY_OFFICIAL_SEAL = "COMPANY_OFFICIAL_SEAL";

    /**
     * 自定义签章占位符
     */
    public static final String CUSTOM_SIGNATURE = "SG_";

    /**
     * 制单人前缀
     */
    public static final String CREATOR_PREFIX = "PCR_";

    /**
     * 制单人签章信息
     */
    public static final String ELECTRONIC_SIGNATURE_PATH_KEY = "制单人信息-电子签章";

    /**
     * 制单人id
     */
    public static final String CREATOR_ID = "制单人信息-制单人id";

    /**
     * 富文本打印HTML标记class：业务侧包裹富文本HTML原文；Aspose导出中间HTML时单元格内容整体按文本转义，
     * 打印引擎按该标记查找文本节点并还原为HTML节点，由iText渲染样式与表格
     */
    public static final String RICH_TEXT_MARK = "jh-richtext";

}
