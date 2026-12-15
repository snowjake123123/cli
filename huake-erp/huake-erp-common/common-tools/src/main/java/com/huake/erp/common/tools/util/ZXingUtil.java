package com.huake.erp.common.tools.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.Binarizer;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.huake.erp.model.system.entity.SysFile;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;


/**
 * 发票二维码识别工具类
 * <p>
 * 支持从 PDF 电子发票或图片文件中提取并解码二维码，解析出发票关键信息：
 * 发票类型、发票代码、发票号码、发票金额、开票日期、校验码等。
 * </p>
 * <p>
 * 支持的输入来源：
 * <ul>
 *   <li>远程文件：OSS / MINIO 来源（通过 {@link SysFile} 对象）</li>
 *   <li>本地文件：{@link File} 对象（支持 PDF 和常见图片格式）</li>
 * </ul>
 * </p>
 *
 * @author wangkai
 * @since 2023-11-24
 */
@Slf4j
public final class ZXingUtil {

    private ZXingUtil() {
    }

    /**
     * 最小合法发票二维码字段数（7段: 类型,代码,号码,金额,日期,校验码,随机码）
     */
    private static final int MIN_INVOICE_FIELDS = 7;

    /**
     * 连接超时 (ms)
     */
    private static final int CONNECT_TIMEOUT = 5_000;

    /**
     * 读取超时 (ms) — PDF 文件可能较大，给予充足时间
     */
    private static final int READ_TIMEOUT = 30_000;

    /**
     * PDF 发票类型的文件扩展名集合（小写）
     */
    private static final java.util.Set<String> PDF_EXTENSIONS =
            java.util.Set.of("pdf");
    /**
     * ofd 发票类型的文件扩展名集合（小写）
     */
    private static final java.util.Set<String> OFD_EXTENSIONS =
            java.util.Set.of("ofd");
    /**
     * xml 发票类型的文件扩展名集合（小写）
     */
    private static final java.util.Set<String> XML_EXTENSIONS =
            java.util.Set.of("xml");

    /**
     * 支持的图片类型扩展名集合（小写）
     */
    private static final java.util.Set<String> IMAGE_EXTENSIONS =
            java.util.Set.of("jpg", "jpeg", "png", "bmp", "gif", "tiff", "tif", "webp");


    // ======================== 公开接口 ========================

    /**
     * 解析远程电子发票文件中的二维码，返回结构化发票信息
     *
     * @param file 电子发票文件（支持 OSS / MINIO 来源的 PDF、OFD、图片、XML 文件）
     * @return 发票解析结果，解析失败返回 null
     */
    public static InvoiceResolveResult parseInvoiceQrCode(SysFile file) {
        try {
            // ========== 新增：XML 文件直接走结构化解析，不进入二维码识别流程 ==========
            if (isXml(file.getFileExt())) {
                return parseXmlInvoiceFromRemote(file);
            }
            String decodedText = decodeFromRemote(file);

            if (StringUtils.isEmpty(decodedText)) {
                log.info("文件中未识别出有效的二维码信息, filePath={}", file.getFilePath());
                return null;
            }

            log.info("从电子发票中识别出的信息为：{}", decodedText);
            return parseQrCodeText(decodedText);
        } catch (Exception e) {
            log.error("解析文件中的二维码出现异常, filePath={}", file.getFilePath(), e);
            return null;
        }
    }

    /**
     * 远程XML发票文件解析入口
     * 复用原有HTTP连接能力，读取流后调用结构化解析
     */
    private static InvoiceResolveResult parseXmlInvoiceFromRemote(SysFile file) {
        if (!isRemoteSource(file)) {
            log.warn("不支持的文件来源类型: {}, filePath={}",
                    file.getFileSourceType(), file.getFilePath());
            return null;
        }

        HttpURLConnection conn = null;
        try {
            conn = openConnection(file.getFilePath());
            if (conn == null) {
                return null;
            }
            try (InputStream is = new BufferedInputStream(conn.getInputStream())) {
                return parseInvoiceFromXml(is, file.getFilePath());
            }
        } catch (Exception e) {
            log.error("解析XML远程文件异常, filePath={}", file.getFilePath(), e);
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 从 XML 电子发票文件中直接解析提取发票核心信息
     * 自动适配两大主流格式：
     * 1. 数电发票（根节点<EInvoice>，英文驼峰字段）
     * 2. 传统增值税电子发票（根节点<Invoice>/<fpdzxx>，拼音缩写字段）
     */
    private static InvoiceResolveResult parseInvoiceFromXml(InputStream is, String filePath) {
        try {
            // XML 安全配置：禁用外部实体，防止 XXE 注入
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(is);
            doc.getDocumentElement().normalize();

            String rootName = doc.getDocumentElement().getNodeName();
            InvoiceResolveResult result = new InvoiceResolveResult();
            result.setRawText("XML结构化解析");
            result.setResolveType("xml");

            // ========== 分支1：数电发票（全电发票）格式 ==========
            if ("EInvoice".equalsIgnoreCase(rootName)) {
                parseEInvoiceXml(doc, result);
                // ========== 分支2：传统增值税电子发票格式 ==========
            } else if ("Invoice".equalsIgnoreCase(rootName)
                    || "fpdzxx".equalsIgnoreCase(rootName)
                    || rootName.contains("增值税")) {
                parseTraditionalInvoiceXml(doc, result);
                // ========== 未知格式：尝试通用匹配，失败则返回null ==========
            } else {
                log.warn("未知XML发票格式，根节点={}, filePath={}", rootName, filePath);
                // 尝试通用模糊匹配，能取到核心字段则返回
                parseCommonInvoiceXml(doc, result);
                if (StringUtils.isEmpty(result.getInvoiceNumber())) {
                    return null;
                }
            }

            // 统一校验核心字段有效性
            if (StringUtils.isEmpty(result.getInvoiceNumber())) {
                log.warn("XML文件未解析到有效发票号码, filePath={}", filePath);
                return null;
            }

            log.info("XML发票解析成功[格式:{}], 发票号码={}, 价税合计={}, 销售方={}, 购买方={}, filePath={}",
                    rootName, result.getInvoiceNumber(), result.getTotalWithoutTax(),
                    result.getSellerName(), result.getBuyerName(), filePath);
            return result;

        } catch (Exception e) {
            log.error("解析 XML 发票文件异常, filePath={}", filePath, e);
            return null;
        }
    }

    /**
     * 解析数电发票XML（EInvoice格式）
     * 两个字段独立解析，各自存储对应节点原始值
     */
    private static void parseEInvoiceXml(Document doc, InvoiceResolveResult result) {
        // ========== 1. 发票大类编码 invoiceTypeCode（对应 EInvoiceType 节点） ==========
        NodeList typeNodeList = doc.getElementsByTagName("EInvoiceType");
        if (typeNodeList.getLength() > 0) {
            Element typeElement = (Element) typeNodeList.item(0);
            NodeList typeCodeList = typeElement.getElementsByTagName("LabelCode");
            if (typeCodeList.getLength() > 0) {
                result.setInvoiceTypeCode(typeCodeList.item(0).getTextContent().trim());
            }
        }


        // ========== 其余字段保持原有逻辑不变 ==========
        result.setInvoiceCode(getXmlNodeText(doc, "InvoiceCode"));
        result.setInvoiceNumber(getXmlNodeText(doc, "InvoiceNumber", "EIid"));
        result.setTotalTaxIncludedAmount(parseBigDecimal(getXmlNodeText(doc, "TotalTax-includedAmount")));
        result.setTotalWithoutTax(parseBigDecimal(getXmlNodeText(doc, "TotalAmWithoutTax")));
        result.setTaxAmount(parseBigDecimal(getXmlNodeText(doc, "TotalTaxAm")));
        result.setSellerName(getXmlNodeText(doc, "SellerName"));
        result.setBuyerName(getXmlNodeText(doc, "BuyerName"));

        String invoiceDate = getXmlNodeText(doc, "IssueTime", "RequestTime");
        if (StringUtils.isNotEmpty(invoiceDate)) {
            invoiceDate = invoiceDate.replaceAll("-", "").substring(0, 8);
            result.setInvoiceDateStr(invoiceDate);
        }

        result.setCheckCode(getXmlNodeText(doc, "CheckCode"));
        result.setDrawerName(getXmlNodeText(doc, "Drawer"));
    }

    /**
     * 解析传统增值税电子发票XML（拼音缩写字段格式）
     */
    private static void parseTraditionalInvoiceXml(Document doc, InvoiceResolveResult result) {
        // 1. 发票类型代码（完整发票种类编码，含介质+专普属性）
        result.setInvoiceTypeCode(getXmlNodeText(doc, "fpzl_dm", "fpzl", "InvoiceTypeCode"));
        // 3. 发票代码
        result.setInvoiceCode(getXmlNodeText(doc, "fpdm", "InvoiceCode"));

        // 4. 发票号码
        result.setInvoiceNumber(getXmlNodeText(doc, "fphm", "InvoiceNumber"));

        // 5. 价税合计（含税总金额）
        result.setTotalTaxIncludedAmount(parseBigDecimal(getXmlNodeText(doc, "jshj", "TotalTax-includedAmount")));

        // 6. 不含税金额
        result.setTotalWithoutTax(parseBigDecimal(getXmlNodeText(doc, "je", "hjje", "TotalAmWithoutTax", "TotalAmount")));

        // 7. 税额
        result.setTaxAmount(parseBigDecimal(getXmlNodeText(doc, "se", "TotalTaxAm")));

        // 8. 销售方名称
        result.setSellerName(getXmlNodeText(doc, "xfmc", "SellerName"));

        // 9. 购买方名称
        result.setBuyerName(getXmlNodeText(doc, "gfmc", "BuyerName"));

        // 10. 开票日期（统一转为yyyyMMdd格式）
        String invoiceDate = getXmlNodeText(doc, "kprq", "IssueDate");
        if (StringUtils.isNotEmpty(invoiceDate)) {
            invoiceDate = invoiceDate.replaceAll("-", "");
            if (invoiceDate.length() > 8) {
                invoiceDate = invoiceDate.substring(0, 8);
            }
            result.setInvoiceDateStr(invoiceDate);
        }

        // 11. 校验码
        result.setCheckCode(getXmlNodeText(doc, "jym", "CheckCode"));

        // 12. 开票人
        result.setDrawerName(getXmlNodeText(doc, "kpr", "Drawer", "开票人"));
    }

    /**
     * 未知格式通用模糊匹配（兜底方案）
     */
    private static void parseCommonInvoiceXml(Document doc, InvoiceResolveResult result) {
        result.setInvoiceNumber(getXmlNodeText(doc, "InvoiceNumber", "fphm", "invoiceNumber", "EIid"));
        result.setInvoiceCode(getXmlNodeText(doc, "InvoiceCode", "fpdm"));

        // 发票类型代码
        result.setInvoiceTypeCode(getXmlNodeText(doc, "InvoiceTypeCode", "fpzl_dm", "fpzl"));

        // 价税合计
        result.setTotalTaxIncludedAmount(parseBigDecimal(getXmlNodeText(doc, "TotalTax-includedAmount", "jshj", "totalAmount")));

        // 不含税金额
        result.setTotalWithoutTax(parseBigDecimal(getXmlNodeText(doc, "TotalAmWithoutTax", "je", "hjje")));

        // 税额
        result.setTaxAmount(parseBigDecimal(getXmlNodeText(doc, "TotalTaxAm", "se")));

        // 购销方
        result.setSellerName(getXmlNodeText(doc, "SellerName", "xfmc"));
        result.setBuyerName(getXmlNodeText(doc, "BuyerName", "gfmc"));

        // 开票日期
        String date = getXmlNodeText(doc, "IssueTime", "kprq", "IssueDate");
        if (StringUtils.isNotEmpty(date)) {
            date = date.replaceAll("-", "");
            if (date.length() >= 8) {
                result.setInvoiceDateStr(date.substring(0, 8));
            }
        }

        // 开票人
        result.setDrawerName(getXmlNodeText(doc, "Drawer", "kpr", "开票人"));
    }

    /**
     * 安全解析BigDecimal，空值返回null
     */
    private static BigDecimal parseBigDecimal(String value) {
        if (StringUtils.isEmpty(value)) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 从XML文档中按多个候选节点名取值，找到第一个非空值即返回
     * 全局节点匹配，无需关心嵌套层级
     */
    private static String getXmlNodeText(Document doc, String... nodeNames) {
        for (String nodeName : nodeNames) {
            NodeList nodeList = doc.getElementsByTagName(nodeName);
            if (nodeList.getLength() > 0) {
                String text = nodeList.item(0).getTextContent();
                if (StringUtils.isNotEmpty(text)) {
                    return text.trim();
                }
            }
        }
        return null;
    }

    /**
     * 解析本地文件（PDF 或图片）中的二维码，返回结构化发票信息
     *
     * @param file 本地文件（支持 PDF 和常见图片格式：jpg/png/bmp 等）
     * @return 发票二维码解析结果，解析失败返回 null
     */
    public static InvoiceResolveResult parseInvoiceQrCodeFromFile(File file) {
        if (file == null || !file.exists()) {
            log.warn("本地文件不存在: {}", file);
            return null;
        }

        try {
            String ext = getFileExtension(file.getName());
            if (isXml(ext)) {
                return decodeFromLocalFileXml(file);
            }
            String decodedText = decodeFromLocalFile(file, ext);

            if (StringUtils.isEmpty(decodedText)) {
                log.info("本地文件中未识别出有效的二维码信息, filePath={}", file.getAbsolutePath());
                return null;
            }

            log.info("从本地文件识别出的信息为：{}", decodedText);
            return parseQrCodeText(decodedText);
        } catch (Exception e) {
            log.error("解析本地文件中的二维码出现异常, filePath={}", file.getAbsolutePath(), e);
            return null;
        }
    }

    private static InvoiceResolveResult decodeFromLocalFileXml(File file) {
        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis)) {
            return parseInvoiceFromXml(bis, file.getAbsolutePath());
        } catch (IOException e) {
            log.error("本地Ofd嵌入图片提取失败, filePath={}", file.getAbsolutePath(), e);
        }
        return null;
    }

    /**
     * 获取电子发票pdf文件中的发票信息（兼容旧接口）
     *
     * @param file 电子发票
     * @return 发票信息原始文本（逗号分隔），解析失败返回 null
     * @deprecated 请使用 {@link #parseInvoiceQrCode(SysFile)} 获取结构化结果
     */
    @Deprecated
    public static String fileDecodeNew(SysFile file) {
        InvoiceResolveResult result = parseInvoiceQrCode(file);
        return result != null ? result.getRawText() : null;
    }


    // ======================== 远程文件解码 ========================

    /**
     * 从远程文件解码二维码（先提取嵌入图片，失败则渲染整页扫描）
     */
    private static String decodeFromRemote(SysFile file) {
        // 先尝试从流中提取嵌入图片解码
        String text = decodeFromStream(file);
        if (StringUtils.isNotEmpty(text)) {
            return text;
        }
        // 若是 PDF，fallback 为整页渲染后扫描
        if (isPdf(file.getFileExt())) {
            text = decodeQrCodeByRendering(file);
        }
        return text;
    }

    /**
     * 边提取边解码流式处理，防止图片集中加载内存爆满
     */
    private static String decodeFromStream(SysFile file) {
        if (!isRemoteSource(file)) {
            log.warn("不支持的文件来源类型: {}, filePath={}",
                    file.getFileSourceType(), file.getFilePath());
            return null;
        }

        HttpURLConnection conn = null;
        try {
            conn = openConnection(file.getFilePath());
            if (conn == null) {
                return null;
            }

            try (InputStream is = new BufferedInputStream(conn.getInputStream())) {
                String ext = file.getFileExt();
                if (isPdf(ext)) {
                    return extractAndDecodeFromPdf(is, file.getFilePath());
                } else if (isOfd(ext)) {
                    // ofd文件读取并解码
                    return extractAndDecodeFromOfd(is, file.getFilePath());
                } else {
                    // 图片文件直接读取并解码
                    BufferedImage image = ImageIO.read(is);
                    return tryDecodeImage(image);
                }
            }
        } catch (Exception e) {
            log.error("二维码识别：读取文件异常, filePath={}", file.getFilePath(), e);
            return null;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Fallback 方案：将 PDF 首页渲染为图片后扫描二维码
     * <p>
     * 适用于二维码以矢量方式绘制（而非嵌入图片）的 PDF 发票
     * </p>
     */
    private static String decodeQrCodeByRendering(SysFile file) {
        HttpURLConnection conn = null;
        try {
            conn = openConnection(file.getFilePath());
            if (conn == null) {
                return null;
            }
            try (InputStream is = new BufferedInputStream(conn.getInputStream())) {
                return renderAndDecodePdf(is, file.getFilePath());
            }
        } catch (Exception e) {
            log.error("二维码识别 Fallback 渲染失败, filePath={}", file.getFilePath(), e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
        return null;
    }

    // ======================== 本地文件解码 ========================

    /**
     * 解码本地文件中的二维码
     */
    private static String decodeFromLocalFile(File file, String ext) {
        if (isPdf(ext)) {
            return decodeFromLocalPdf(file);
        } else if (isOfd(ext)) {
            return decodeFromLocalOfd(file);
        } else if (isImage(ext)) {
            return decodeFromLocalImage(file);
        } else {
            // 未知扩展名, 先尝试当图片处理, 失败则尝试当 PDF
            log.info("未知文件扩展名 '{}', 将依次尝试图片和PDF解析", ext);
            String text = decodeFromLocalImage(file);
            if (StringUtils.isEmpty(text)) {
                text = decodeFromLocalPdf(file);
            }
            return text;
        }
    }

    /**
     * 解码本地图片文件中的二维码
     */
    private static String decodeFromLocalImage(File file) {
        try {
            BufferedImage image = ImageIO.read(file);
            return tryDecodeImage(image);
        } catch (IOException e) {
            log.error("本地图片读取失败, filePath={}", file.getAbsolutePath(), e);
            return null;
        }
    }

    /**
     * 解码本地 PDF 文件中的二维码（先提取嵌入图，失败再渲染整页）
     */
    private static String decodeFromLocalPdf(File file) {
        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis)) {
            // 先尝试提取嵌入图片解码
            String text = extractAndDecodeFromPdf(bis, file.getAbsolutePath());
            if (StringUtils.isNotEmpty(text)) {
                return text;
            }
        } catch (IOException e) {
            log.error("本地PDF嵌入图片提取失败, filePath={}", file.getAbsolutePath(), e);
        }

        // Fallback: 渲染整页后扫描
        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis)) {
            return renderAndDecodePdf(bis, file.getAbsolutePath());
        } catch (IOException e) {
            log.error("本地PDF渲染解码失败, filePath={}", file.getAbsolutePath(), e);
        }
        return null;
    }


    /**
     * 解码本地 Ofd 文件中的二维码（先提取嵌入图，失败再渲染整页）
     */
    private static String decodeFromLocalOfd(File file) {
        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis)) {
            // 先尝试提取嵌入图片解码
            String text = extractAndDecodeFromOfd(bis, file.getAbsolutePath());
            if (StringUtils.isNotEmpty(text)) {
                return text;
            }
        } catch (IOException e) {
            log.error("本地Ofd嵌入图片提取失败, filePath={}", file.getAbsolutePath(), e);
        }

        // Fallback: 渲染整页后扫描
        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis)) {
            return renderAndDecodePdf(bis, file.getAbsolutePath());
        } catch (IOException e) {
            log.error("本地Ofd渲染解码失败, filePath={}", file.getAbsolutePath(), e);
        }
        return null;
    }


    // ======================== PDF 解析核心 ========================

    /**
     * 从 PDF 流中提取嵌入的图片并逐一尝试解码
     */
    private static String extractAndDecodeFromPdf(InputStream is, String filePath) {
        try (PDDocument pdDocument = PDDocument.load(
                is, org.apache.pdfbox.io.MemoryUsageSetting.setupTempFileOnly())) {
            if (pdDocument.isEncrypted()) {
                log.error("二维码识别：PDF文件是加密的, filePath={}", filePath);
                return null;
            }

            PDPage page = pdDocument.getPage(0);
            PDResources resources = page.getResources();

            for (COSName name : resources.getXObjectNames()) {
                if (resources.isImageXObject(name)) {
                    PDImageXObject obj = (PDImageXObject) resources.getXObject(name);
                    BufferedImage image = obj.getImage();
                    String decoded = tryDecodeImage(image);
                    if (decoded != null) {
                        return decoded;
                    }
                }
            }
        } catch (IOException e) {
            log.error("二维码识别：解析 PDF 文档异常, filePath={}", filePath, e);
        }
        return null;
    }

    /**
     * 将 PDF 首页渲染为位图后扫描二维码
     */
    private static String renderAndDecodePdf(InputStream is, String filePath) {
        try (PDDocument pdDocument = PDDocument.load(
                is, org.apache.pdfbox.io.MemoryUsageSetting.setupTempFileOnly())) {
            if (pdDocument.isEncrypted()) {
                log.warn("二维码识别 Fallback：PDF文件是加密的, 无法渲染, filePath={}", filePath);
                return null;
            }

            PDFRenderer renderer = new PDFRenderer(pdDocument);

            // 尝试 300 DPI 渲染（兼顾清晰度和内存占用）
            BufferedImage pageImage = renderer.renderImageWithDPI(0, 300, ImageType.RGB);
            String text = tryDecodeImage(pageImage);
            if (text != null) {
                return text;
            }

            // 300DPI 失败，尝试 150DPI（某些情况下低 DPI 反而更容易对齐 QR 模块网格）
            pageImage = renderer.renderImageWithDPI(0, 150, ImageType.RGB);
            return tryDecodeImage(pageImage);
        } catch (IOException e) {
            log.error("二维码识别 Fallback 渲染失败, filePath={}", filePath, e);
        }
        return null;
    }

    /**
     * 从 OFD 电子发票文件中提取二维码图片并解码
     * OFD 本质为 ZIP 压缩包，直接遍历包内所有图片资源，逐一尝试识别二维码
     *
     * @param is       OFD 文件输入流
     * @param filePath 文件路径（用于日志排查）
     * @return 二维码解码文本，解析失败返回 null
     */
    private static String extractAndDecodeFromOfd(InputStream is, String filePath) {
        ZipInputStream zipIs = null;
        try {
            zipIs = new ZipInputStream(is);
            ZipEntry entry;

            // 遍历压缩包内所有文件
            while ((entry = zipIs.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }

                String entryName = entry.getName().toLowerCase();
                String ext = getFileExtension(entryName);

                // 仅处理图片格式文件
                if (!isImage(ext)) {
                    continue;
                }

                // 读取图片完整字节
                byte[] imageBytes = readZipEntryBytes(zipIs);
                if (imageBytes == null || imageBytes.length == 0) {
                    continue;
                }

                try (ByteArrayInputStream bais = new ByteArrayInputStream(imageBytes)) {
                    BufferedImage image = ImageIO.read(bais);
                    // 复用原有多策略解码逻辑
                    String decoded = tryDecodeImage(image);
                    if (decoded != null) {
                        return decoded;
                    }
                } catch (IOException e) {
                    log.debug("OFD内图片[{}]读取失败, filePath={}", entryName, filePath, e);
                }
            }

            log.info("OFD文件中未找到可识别的二维码图片, filePath={}", filePath);
            return null;
        } catch (IOException e) {
            log.error("二维码识别：解析 OFD 文档异常, filePath={}", filePath, e);
            return null;
        } finally {
            // 关闭压缩流，不关闭外层输入流（由调用方负责）
            if (zipIs != null) {
                try {
                    zipIs.closeEntry();
                } catch (IOException ignored) {
                }
            }
        }
    }

    /**
     * 读取 ZIP 单个条目完整字节
     */
    private static byte[] readZipEntryBytes(ZipInputStream zipIs) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int len;
            while ((len = zipIs.read(buffer)) != -1) {
                baos.write(buffer, 0, len);
            }
            return baos.toByteArray();
        }
    }
    // ======================== 二维码解码 ========================

    /**
     * 单张图片多策略解码，并在完成后立即释放原生内存。
     * <p>
     * 解码管线（优先级从高到低）：
     * <ol>
     *   <li>HybridBinarizer + PURE_BARCODE（适用标准清晰二维码，速度最快）</li>
     *   <li>HybridBinarizer + TRY_HARDER + ALSO_INVERTED（适用普通发票照片，兼容反色）</li>
     *   <li>GlobalHistogramBinarizer + TRY_HARDER + ALSO_INVERTED（适用带 Logo、低对比度、灰底截图）</li>
     * </ol>
     * </p>
     */
    private static String tryDecodeImage(BufferedImage image) {
        if (image == null) {
            return null;
        }
        try {
            // 第一轮: HybridBinarizer + PURE_BARCODE (适用标准清晰二维码)
            String text = tryDecode(image, true, true);
            text = extractRealQrCodeText(text);
            if (isValidInvoiceQrCode(text)) {
                return text;
            }
            // 第二轮: HybridBinarizer + TRY_HARDER + ALSO_INVERTED (适用普通发票照片)
            text = tryDecode(image, false, true);
            text = extractRealQrCodeText(text);
            if (isValidInvoiceQrCode(text)) {
                return text;
            }
            // 第三轮: GlobalHistogramBinarizer + TRY_HARDER + ALSO_INVERTED (适用特殊情况)
            text = tryDecode(image, false, false);
            text = extractRealQrCodeText(text);
            if (isValidInvoiceQrCode(text)) {
                return text;
            }
            return null;
        } finally {
            image.flush(); // 立刻释放内存
        }
    }

    /**
     * 尝试解码单张图片中的二维码
     *
     * @param image       图片
     * @param pureBarcode 是否启用 PURE_BARCODE hint
     * @param useHybrid   是否使用 HybridBinarizer (false 则使用 GlobalHistogramBinarizer)
     * @return 解码文本, 失败返回 null
     */
    private static String tryDecode(BufferedImage image, boolean pureBarcode, boolean useHybrid) {
        try {
            MultiFormatReader reader = new MultiFormatReader();
            Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
            hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
            hints.put(DecodeHintType.POSSIBLE_FORMATS, Arrays.asList(BarcodeFormat.QR_CODE));
            if (pureBarcode) {
                hints.put(DecodeHintType.PURE_BARCODE, Boolean.TRUE);
            }

            LuminanceSource source = new BufferedImageLuminanceSource(image);
            Binarizer binarizer = useHybrid
                    ? new HybridBinarizer(source)
                    : new GlobalHistogramBinarizer(source);
            BinaryBitmap bitmap = new BinaryBitmap(binarizer);
            Result result = reader.decode(bitmap, hints);
            return result != null ? result.getText() : null;
        } catch (Exception e) {
            // 解码失败（图片不含二维码或无法识别），属于正常情况
            log.debug("图片二维码解码失败（pureBarcode={}, useHybrid={}）: {}",
                    pureBarcode, useHybrid, e.getMessage());
            return null;
        }
    }


    // ======================== 解析二维码文本 ========================

    /**
     * 将二维码文本解析为结构化的 InvoiceResolveResult
     * <p>
     * 金额字段规则：
     * 1. 传统税控发票（有发票代码）：金额字段为不含税金额
     * 2. 数电发票（无发票代码）：金额字段为价税合计（含税）
     * </p>
     */
    private static InvoiceResolveResult parseQrCodeText(String text) {
        String[] fields = text.split(",", -1);
        if (fields.length < MIN_INVOICE_FIELDS) {
            log.warn("二维码文本字段数不足（预期>={}, 实际={}）, 原文: {}",
                    MIN_INVOICE_FIELDS, fields.length, text);
            return null;
        }

        try {
            InvoiceResolveResult result = new InvoiceResolveResult();
            result.setRawText(text);
            result.setResolveType("qrcode");

            // 标准格式: [0]版本, [1]类型代码, [2]发票代码, [3]发票号码, [4]金额, [5]日期, [6]校验码, [7]随机码
            result.setInvoiceTypeCode(fields[1]);
            String invoiceCode = fields[2];
            result.setInvoiceCode(invoiceCode);
            result.setInvoiceNumber(fields[3]);

            if (StringUtils.isNotEmpty(fields[4])) {
                BigDecimal amount = new BigDecimal(fields[4]);
                // 核心判断：发票代码为空 → 数电发票，金额为价税合计
                if (StringUtils.isEmpty(invoiceCode)) {
                    result.setTotalTaxIncludedAmount(amount);
                    // 发票代码非空 → 传统税控发票，金额为不含税
                } else {
                    result.setTotalWithoutTax(amount);
                }
            }

            result.setInvoiceDateStr(fields[5]);
            if (fields.length > 6) {
                result.setCheckCode(fields[6]);
            }
            return result;
        } catch (Exception e) {
            log.error("二维码字段解析异常, 原文: {}", text, e);
            return null;
        }
    }

    /**
     * 校验二维码文本是否像发票二维码（至少包含足够数量的逗号分隔段）
     */
    private static boolean isValidInvoiceQrCode(String text) {
        if (StringUtils.isEmpty(text)) {
            return false;
        }
        String[] parts = text.split(",", -1);
        return parts.length >= MIN_INVOICE_FIELDS;
    }

    /**
     * 提取真实的二维码文本（兼容二维码内容为查验平台 URL 的情况）
     */
    private static String extractRealQrCodeText(String text) {
        if (StringUtils.isEmpty(text)) {
            return text;
        }
        // 若数电发票扫出来是网页 URL (如 https://inv-veri.chinatax.gov.cn/xg1.html?qrCode=01%2C...)
        if (text.startsWith("http")) {
            if (text.contains("qrCode=")) {
                try {
                    String qr = text.substring(text.indexOf("qrCode=") + 7);
                    int ampIndex = qr.indexOf('&');
                    if (ampIndex > -1) {
                        qr = qr.substring(0, ampIndex);
                    }
                    return java.net.URLDecoder.decode(qr, "UTF-8");
                } catch (Exception e) {
                    log.warn("URL 解码二维码参数失败: {}", text);
                }
            }
        }
        return text;
    }


    // ======================== 工具方法 ========================

    /**
     * 判断文件扩展名是否为 PDF
     */
    private static boolean isPdf(String ext) {
        return StringUtils.isNotEmpty(ext)
                && PDF_EXTENSIONS.contains(ext.toLowerCase());
    }

    /**
     * 判断文件扩展名是否为xml
     */
    private static boolean isXml(String ext) {
        return StringUtils.isNotEmpty(ext)
                && XML_EXTENSIONS.contains(ext.toLowerCase());
    }

    /**
     * 判断文件扩展名是否为ofd
     */
    private static boolean isOfd(String ext) {
        return StringUtils.isNotEmpty(ext)
                && OFD_EXTENSIONS.contains(ext.toLowerCase());
    }

    /**
     * 判断文件扩展名是否为支持的图片格式
     */
    private static boolean isImage(String ext) {
        return StringUtils.isNotEmpty(ext)
                && IMAGE_EXTENSIONS.contains(ext.toLowerCase());
    }

    /**
     * 判断是否为远程文件来源
     */
    private static boolean isRemoteSource(SysFile file) {
        return "OSS".equalsIgnoreCase(file.getFileSourceType())
                || "MINIO".equalsIgnoreCase(file.getFileSourceType());
    }

    /**
     * 从文件名中提取扩展名（不含点号），未找到返回空字符串
     */
    private static String getFileExtension(String fileName) {
        if (StringUtils.isEmpty(fileName)) {
            return "";
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIndex + 1);
    }

    /**
     * 打开 HTTP 连接并校验响应状态
     *
     * @param fileUrl 文件 URL
     * @return 已打开的连接, 失败返回 null（调用方需负责 disconnect）
     */
    private static HttpURLConnection openConnection(String fileUrl) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(fileUrl).openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestMethod("GET");

            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                log.error("二维码识别：HTTP 请求失败, responseCode={}, filePath={}",
                        conn.getResponseCode(), fileUrl);
                conn.disconnect();
                return null;
            }
            return conn;
        } catch (IOException e) {
            log.error("二维码识别：打开连接异常, filePath={}", fileUrl, e);
            return null;
        }
    }


    // ======================== 通用二维码原文解码（报关税单等非发票场景） ========================

    /**
     * 通用二维码原文解码：不解析发票字段结构、不做发票格式校验，返回二维码原始文本。
     * <p>
     * 适用于货物报关单等非发票二维码场景。解码管线与发票识别一致：
     * PDF 先提取嵌入图片解码，失败后将首页按 300/150 DPI 渲染为位图扫描；
     * 图片文件直接多策略解码。
     * </p>
     *
     * @param content 文件字节内容
     * @param ext     文件扩展名（不含点，如 pdf/jpg/jpeg/png）
     * @return 二维码原文，未识别返回 null
     */
    public static String decodeRawText(byte[] content, String ext) {
        if (content == null || content.length == 0) {
            return null;
        }
        String lower = ext == null ? "" : ext.toLowerCase();
        if (isPdf(lower)) {
            // 先尝试提取嵌入图片解码
            try (ByteArrayInputStream bais = new ByteArrayInputStream(content)) {
                String text = extractAndDecodeFromPdfRaw(bais, "bytes");
                if (StringUtils.isNotEmpty(text)) {
                    return text;
                }
            } catch (IOException e) {
                log.error("通用二维码解码：PDF 嵌入图片提取异常", e);
            }
            // 回退首页渲染扫描
            try (ByteArrayInputStream bais = new ByteArrayInputStream(content)) {
                return renderAndDecodePdfRaw(bais, "bytes");
            } catch (IOException e) {
                log.error("通用二维码解码：PDF 渲染异常", e);
            }
            return null;
        }
        if (isImage(lower)) {
            try (ByteArrayInputStream bais = new ByteArrayInputStream(content)) {
                BufferedImage image = ImageIO.read(bais);
                return tryDecodeImageRaw(image);
            } catch (IOException e) {
                log.error("通用二维码解码：图片读取异常, ext={}", ext, e);
            }
        }
        return null;
    }

    /**
     * PDF 提取嵌入图片并按原文口径解码（不做发票格式校验）
     */
    private static String extractAndDecodeFromPdfRaw(InputStream is, String filePath) {
        try (PDDocument pdDocument = PDDocument.load(
                is, org.apache.pdfbox.io.MemoryUsageSetting.setupTempFileOnly())) {
            if (pdDocument.isEncrypted()) {
                log.warn("通用二维码解码：PDF 文件加密, filePath={}", filePath);
                return null;
            }
            PDPage page = pdDocument.getPage(0);
            PDResources resources = page.getResources();
            for (COSName name : resources.getXObjectNames()) {
                if (resources.isImageXObject(name)) {
                    PDImageXObject obj = (PDImageXObject) resources.getXObject(name);
                    String decoded = tryDecodeImageRaw(obj.getImage());
                    if (decoded != null) {
                        return decoded;
                    }
                }
            }
        } catch (IOException e) {
            log.error("通用二维码解码：解析 PDF 异常, filePath={}", filePath, e);
        }
        return null;
    }

    /**
     * PDF 首页渲染为位图后按原文口径解码（300 DPI 失败回退 150 DPI）
     */
    private static String renderAndDecodePdfRaw(InputStream is, String filePath) {
        try (PDDocument pdDocument = PDDocument.load(
                is, org.apache.pdfbox.io.MemoryUsageSetting.setupTempFileOnly())) {
            if (pdDocument.isEncrypted()) {
                log.warn("通用二维码解码：PDF 加密无法渲染, filePath={}", filePath);
                return null;
            }
            PDFRenderer renderer = new PDFRenderer(pdDocument);
            BufferedImage pageImage = renderer.renderImageWithDPI(0, 300, ImageType.RGB);
            String text = tryDecodeImageRaw(pageImage);
            if (text != null) {
                return text;
            }
            pageImage = renderer.renderImageWithDPI(0, 150, ImageType.RGB);
            return tryDecodeImageRaw(pageImage);
        } catch (IOException e) {
            log.error("通用二维码解码：渲染失败, filePath={}", filePath, e);
        }
        return null;
    }

    /**
     * 单张图片多策略原文解码（同 tryDecodeImage 三策略，但不做发票格式校验、不做 URL 提取）
     */
    private static String tryDecodeImageRaw(BufferedImage image) {
        if (image == null) {
            return null;
        }
        try {
            String text = tryDecode(image, true, true);
            if (StringUtils.isNotEmpty(text)) {
                return text;
            }
            text = tryDecode(image, false, true);
            if (StringUtils.isNotEmpty(text)) {
                return text;
            }
            return tryDecode(image, false, false);
        } finally {
            image.flush();
        }
    }

    // ======================== 本地测试入口 ========================

    /**
     * 本地测试入口方法
     */
    public static void main(String[] args) {
//        if (args.length > 0) {
        // 从命令行参数读取本地文件路径
        String ofd = "D:\\1\\发票(1)/_YWDJH202503281339318076401.ofd";
        String xml = "D:\\1\\发票(1)/266120000001_23233941_西安齐鹿软件技术有限公司.xml";
        String pdf = "D:\\1\\中成发票/1760902233668644865_发票.png";
        File localFile = new File(xml);
        System.out.println("解析本地文件: " + localFile.getAbsolutePath());
        InvoiceResolveResult result = parseInvoiceQrCodeFromFile(localFile);
        printResult(result);
//        } else {
//            // 默认测试远程文件
//            SysFile sysFile = new SysFile();
//            sysFile.setFileSourceType("OSS");
//            sysFile.setFileExt("PDF");
//            sysFile.setFilePath(
//                    "https://oss-dev.jiufire.com/temp/preview/cf1976d725bdb08a064e1d2db11bbf81/102.85.pdf"
//            );
//            System.out.println("解析远程文件: " + sysFile.getFilePath());
//            System.out.println("结果: " + fileDecodeNew(sysFile));
//        }
    }

    private static void printResult(InvoiceResolveResult result) {
        if (result == null) {
            System.out.println("识别失败: 未能解析出发票二维码信息");
            return;
        }
        System.out.println("====== 发票信息 ======");
        System.out.println("原始文本: " + result.getRawText());
        System.out.println("类型代码: " + result.getInvoiceTypeCode());
        System.out.println("发票来源: " + result.convertInvoiceSource());
        System.out.println("发票转化票种: " + result.convertInvoiceKind());
        System.out.println("发票代码: " + result.getInvoiceCode());
        System.out.println("发票号码: " + result.getInvoiceNumber());
        System.out.println("价税合计: " + result.getTotalTaxIncludedAmount());
        System.out.println("发票金额不含税: " + result.getTotalWithoutTax());
        System.out.println("税额: " + result.getTaxAmount());
        System.out.println("开票日期: " + result.getInvoiceDateStr());
        System.out.println("校  验 码: " + result.getCheckCode());
        System.out.println("销方名称: " + result.getSellerName());
        System.out.println("购买方名称: " + result.getBuyerName());
        System.out.println("开票人名称: " + result.getDrawerName());
    }
}
