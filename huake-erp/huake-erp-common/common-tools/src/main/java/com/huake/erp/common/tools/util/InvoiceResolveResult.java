package com.huake.erp.common.tools.util;

import com.huake.erp.fms.enums.FmsInvoiceKindEnum;
import com.huake.erp.fms.enums.FmsInvoiceSourceEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 发票二维码解析结果
 * <p>
 * 发票二维码标准格式（逗号分隔）：
 * 发票类型代码, 发票代码, 发票号码, 发票金额, 开票日期, 校验码[, 随机摘要...]
 * </p>
 *
 * @author xiaokang
 * @since 2026-06-05
 */
@Data
public class InvoiceResolveResult {

    /**
     * 原始二维码文本内容
     */
    private String rawText;
    /**
     * 解析类型：qrcode、xml等
     */
    private String resolveType;
    /**
     * 发票类型：1进项发票 2销项发票 3其他票据
     */
    @ApiModelProperty("发票类型：1进项发票 2销项发票 3其他票据")
    private Integer invoiceType;

    /**
     * 发票类型代码如
     * 1. qrcode / ofd：遵循国标二维码编码规则
     * - 01=增值税专用发票、04=增值税普通发票、10=电子普票、11=电子专票 → 增值税发票管理系统(0)
     * - 31=数电专票、32=数电普票 → 电子发票服务平台(1)
     * 2. xml：结构化解析，分数电XML和传统XML
     * - 数电XML：类型码01代表「电子发票」，无发票代码 → 电子发票服务平台(1)
     * - 传统XML：编码规则与二维码完全一致
     */
    private String invoiceTypeCode;

    /**
     * 发票代码
     */
    private String invoiceCode;

    /**
     * 发票号码
     */
    private String invoiceNumber;

    /**
     * 价税合计
     */
    private BigDecimal totalTaxIncludedAmount;

    /**
     * 不含税金额
     */
    private BigDecimal totalWithoutTax;
    /**
     * 税额
     */
    private BigDecimal taxAmount;

    /**
     * 开票日期（原始字符串，如 20240307）
     */
    private String invoiceDateStr;

    /**
     * 校验码
     */
    private String checkCode;
    /**
     * 销售方名称
     */
    @ApiModelProperty("销售方名称")
    private String sellerName;
    /**
     * 购买方名称
     */
    @ApiModelProperty("购买方名称")
    private String buyerName;
    /**
     * 开票人
     */
    @ApiModelProperty("开票人")
    private String drawerName;
    /**
     * 是否正数发票：1是 0否
     */
    @ApiModelProperty("是否正数发票：1是 0否")
    @NotNull(message = "是否正数发票不能为空")
    private Boolean positiveFlag;

    /**
     * 转换发票来源
     * 0 = 增值税发票管理系统（税控系统开具的传统发票、电子专/普票）
     * 1 = 电子发票服务平台（数电/全电发票）
     *
     * <p>
     * 不同解析类型的编码规则区分：
     * 1. qrcode / ofd：遵循国标二维码编码规则
     * - 增值税系统(0)：01=专票、04=普票、10=电子普票、11=电子专票
     * - 电子发票服务平台(1)：31=数电专票、32=数电普票（3开头均为数电票）
     * 2. xml：结构化解析
     * - 数电XML：无发票代码，统一归为电子发票服务平台(1)
     * - 传统XML：编码规则与二维码完全一致
     *
     * @return 发票来源编码
     */
    public Integer convertInvoiceSource() {
        if (StringUtils.isEmpty(invoiceTypeCode)) {
            return null;
        }

        String type = StringUtils.defaultString(resolveType, "qrcode");

        switch (type) {
            // 二维码 / OFD内嵌二维码：通用规则，3开头为数电票，其余为税控系统
            case "qrcode":
            case "ofd":
                return invoiceTypeCode.startsWith("3")
                        ? FmsInvoiceSourceEnum.ELECTRONIC_INVOICE_PLATFORM.getValue()
                        : FmsInvoiceSourceEnum.VAT_INVOICE_SYSTEM.getValue();

            // XML结构化解析：区分数电XML和传统XML
            case "xml":
                // 数电发票无发票代码 → 电子发票服务平台
                if (StringUtils.isEmpty(invoiceCode)) {
                    return FmsInvoiceSourceEnum.ELECTRONIC_INVOICE_PLATFORM.getValue();
                }
                // 传统XML：与二维码编码规则一致
                return invoiceTypeCode.startsWith("3")
                        ? FmsInvoiceSourceEnum.ELECTRONIC_INVOICE_PLATFORM.getValue()
                        : FmsInvoiceSourceEnum.VAT_INVOICE_SYSTEM.getValue();

            default:
                return null;
        }
    }

    /**
     * 转换发票票种
     * 1.数电发票 2.数电纸质发票 3.增值税电子专用发票 4.增值税电子发票 5.增值税专用发票 6.增值税普通发票 7.其他票据
     *
     * @return 发票票种编码
     */
    public Integer convertInvoiceKind() {
        // 编码为空兜底为其他票据
        if (StringUtils.isEmpty(invoiceTypeCode)) {
            return null;
        }

        // 数电纸质发票（示例：编码33对应数电纸质，按实际业务规则调整）
        if ("33".equals(invoiceTypeCode)) {
            return FmsInvoiceKindEnum.E_INVOICE_PAPER.getKind();
        }
        // 其余3开头均为数电电子发票
        if (invoiceTypeCode.startsWith("3")) {
            return FmsInvoiceKindEnum.E_INVOICE.getKind();
        }
        if ("11".equals(invoiceTypeCode)) {
            return FmsInvoiceKindEnum.VAT_E_SPECIAL.getKind();
        }
        if ("10".equals(invoiceTypeCode)) {
            return FmsInvoiceKindEnum.VAT_E_NORMAL.getKind();
        }
        if ("04".equals(invoiceTypeCode)) {
            return FmsInvoiceKindEnum.VAT_PAPER_NORMAL.getKind();
        }
        if ("01".equals(invoiceTypeCode)) {
            return FmsInvoiceKindEnum.VAT_PAPER_SPECIAL.getKind();
        }

        // 未知类型兜底为其他票据
        return null;
    }
}
