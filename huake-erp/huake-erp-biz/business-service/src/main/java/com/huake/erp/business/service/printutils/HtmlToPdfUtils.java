package com.huake.erp.business.service.printutils;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.aspose.cells.DocxSaveOptions;
import com.aspose.cells.HtmlSaveOptions;
import com.aspose.cells.License;
import com.aspose.cells.PageOrientationType;
import com.aspose.cells.PageSetup;
import com.aspose.cells.PaperSizeType;
import com.aspose.cells.PdfSaveOptions;
import com.aspose.cells.Picture;
import com.aspose.cells.PictureCollection;
import com.aspose.cells.SaveFormat;
import com.aspose.cells.Workbook;
import com.aspose.cells.Worksheet;
import com.aspose.words.FontSettings;
import com.huake.erp.business.service.print.BizExcelPrintService;
import com.huake.erp.business.service.print.PrintSignatureConstants;
import com.huake.erp.business.service.printutils.getpos.PdfUtils;
import com.huake.erp.model.base.constants.NumberConstants;
import com.itextpdf.html2pdf.ConverterProperties;
import com.itextpdf.html2pdf.HtmlConverter;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.AffineTransform;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.xobject.PdfFormXObject;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.font.FontProvider;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Image;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfGState;
import com.itextpdf.text.pdf.PdfStamper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.Elements;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Itext7转换工具类
 */
@Slf4j
public class HtmlToPdfUtils {


    private static final Pattern AMOUNT_PATTERN = Pattern.compile("^-?(0|[1-9]\\d{0,11})\\.?(\\d\\d)?"); // 不考虑分隔符的正确性
    private static final char[] RMB_NUMS = "零壹贰叁肆伍陆柒捌玖".toCharArray();
    private static final String[] UNITS = {"元", "角", "分", "整"};
    private static final String[] U1 = {"", "拾", "佰", "仟"};
    private static final String[] U2 = {"", "万", "亿"};

    /**
     * 简单匹配：找到第一个包含img的span，且有position:absolute样式
     */
    private static Pattern logoPattern = Pattern.compile(
            "<span[^>]*style=[\"'][^\"']*position:\\s*absolute[^\"']*[\"'][^>]*>.*?<img[^>]*>.*?</span>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

//    public static void main(String[] args) throws IOException {
//        long startTime = System.currentTimeMillis();
//        //       html文件所在相对路径
//        String htmlFile = "D:\\1\\1.html";
//        //       pdf文件存储相对路径
//        String pdfFile = "D:\\1\\1.pdf";
//        //        自定义水印
//        String waterMarkText = "";
//        InputStream inputStream = new FileInputStream(htmlFile);
//        OutputStream outputStream = new FileOutputStream(pdfFile);
//        //微软雅黑在windows系统里的位置如下，linux系统直接拷贝该文件放在linux目录下即可
//        //        String fontPath = "src/main/resources/font/STHeiti Light.ttc,0";
//        String fontPath = "C:\\Windows\\Fonts\\simsun.ttc,0";

    /// /        HtmlToPdfUtils.convertToPdf(inputStream, waterMarkText, fontPath, outputStream);
    /// /        convertToPdf(htmlFile, fontPath, pdfFile);
//
//        String htmlContent = readInputStremString(inputStream);
//        // 使用Jsoup解析HTML，并进行标准化处理
//        html2Pdf(htmlContent, pdfFile);
//        log.info("转换结束，耗时：{}ms" + (System.currentTimeMillis() - startTime));
//        BigDecimal amount = new BigDecimal("3");
//        System.out.println(convertToChineseCurrency(amount));
//    }
    @SneakyThrows
    public static void processImage(String htmlPath) {
        // 读取生成的HTML内容并修改图片样式（排除logo）
        String htmlContent = Files.readString(new File(htmlPath).toPath(), StandardCharsets.UTF_8);
        // 添加CSS样式：只对position:absolute的元素进行居中处理
        String cssStyles = "<style type=\"text/css\">\n" +
                "/* 1. 【关键】隐藏那个用来“撑高度”的、多余的span */\n" +
                "span[style*=\"position:absolute\"] + span {\n" +
                "    display: none !important;\n" +
                "}\n" +
                "\n" +
                "/* 2. 让图片容器自己变成一个“表格单元格”，用它来居中图片 */\n" +
                "span[style*=\"position:absolute\"] {\n" +
                "    position: static !important;\n" +
                "    display: table-cell !important;\n" +
                "    \n" +
                "    /* 让这个“单元格”负责垂直居中 */\n" +
                "    vertical-align: middle !important; \n" +
                "    \n" +
                "    /* 让这个“单元格”负责水平居中 */\n" +
                "    text-align: center !important;\n" +
                "\n" +
                "    /* 【关键】覆盖Aspose写的内联width和height，让它撑满父级<td> */\n" +
                "    width: 100vw !important; /* 使用vw单位强制它获取最大宽度 */\n" +
                "    height: 100% !important;\n" +
                "\n" +
                "    /* 清除Aspose附加的位移 */\n" +
                "    margin: 0 !important;\n" +
                "}\n" +
                "\n" +
                "/* 3. 图片只需简单地设置为inline-block，以响应父级的居中 */\n" +
                "img {\n" +
                "    display: inline-block !important;\n" +
                "    margin: 0 !important;\n" +
                "}\n" +
                "</style>\n";

        // 在HTML中插入CSS样式 - 针对Aspose.Cells生成的特殊HTML格式
        String modifiedHtml;
        if (htmlContent.contains("</head>")) {
            modifiedHtml = htmlContent.replace("</head>", cssStyles + "</head>");
        } else {
            // 如果没有head标签，在开头添加
            modifiedHtml = cssStyles + htmlContent;
        }

//        modifiedHtml = processTableImageStyles(modifiedHtml);

        // 将修改后的HTML写回文件
        Files.writeString(new File(htmlPath).toPath(), modifiedHtml);
    }


    public static void main(String[] args) throws IOException {


        long old = System.currentTimeMillis();
        // 测试html转pdf
        String htmlFile = "E:\\work\\html转pdf图片数据\\1942756980389572609_463_htmlFile.html";
        String htmlFile1 = "E:\\work\\html转pdf图片数据\\1942756980389572609_463_htmlFile1.html";
        String htmlFile2 = "F:\\workspace\\open-source\\excel-to-pdf-converter\\demo2\\document\\2.html";
        String pdfPath = "E:\\work\\html转pdf图片数据\\1942756980389572609_463_htmlFile.pdf";
        String pdf2Path = "E:\\work\\html转pdf图片数据\\1942756980389572609_463_htmlFile2.pdf";

        // 读取生成的HTML内容并修改图片样式（排除logo）
        String htmlContent = Files.readString(new File(htmlFile).toPath(), StandardCharsets.UTF_8);
        // 添加CSS样式：只对position:absolute的元素进行居中处理
        String cssStyles = "<style type=\"text/css\">\n" +
                "/* 1. 【关键】隐藏那个用来“撑高度”的、多余的span */\n" +
                "span[style*=\"position:absolute\"] + span {\n" +
                "    display: none !important;\n" +
                "}\n" +
                "\n" +
                "/* 2. 让图片容器自己变成一个“表格单元格”，用它来居中图片 */\n" +
                "span[style*=\"position:absolute\"] {\n" +
                "    position: static !important;\n" +
                "    display: table-cell !important;\n" +
                "    \n" +
                "    /* 让这个“单元格”负责垂直居中 */\n" +
                "    vertical-align: middle !important; \n" +
                "    \n" +
                "    /* 让这个“单元格”负责水平居中 */\n" +
                "    text-align: center !important;\n" +
                "\n" +
                "    /* 【关键】覆盖Aspose写的内联width和height，让它撑满父级<td> */\n" +
                "    width: 100vw !important; /* 使用vw单位强制它获取最大宽度 */\n" +
                "    height: 100% !important;\n" +
                "\n" +
                "    /* 清除Aspose附加的位移 */\n" +
                "    margin: 0 !important;\n" +
                "}\n" +
                "\n" +
                "/* 3. 图片只需简单地设置为inline-block，以响应父级的居中 */\n" +
                "img {\n" +
                "    display: inline-block !important;\n" +
                "    margin: 0 !important;\n" +
                "}\n" +
                "</style>\n";

        // 在HTML中插入CSS样式 - 针对Aspose.Cells生成的特殊HTML格式
        String modifiedHtml;
        if (htmlContent.contains("</head>")) {
            modifiedHtml = htmlContent.replace("</head>", cssStyles + "</head>");
        } else {
            // 如果没有head标签，在开头添加
            modifiedHtml = cssStyles + htmlContent;
        }

        modifiedHtml = processTableImageStyles(modifiedHtml);

        // 将修改后的HTML写回文件
        Files.write(new File(htmlFile1).toPath(), modifiedHtml.getBytes(StandardCharsets.UTF_8));

        // 转化用时
        long now = System.currentTimeMillis();
        System.out.println("处理html中的图片耗时：" + ((now - old) / 1000.0) + "秒");

//        convertToPdf(htmlFile2, null, pdfPath, pdf2Path, null, true);
        System.out.println("转换完成");
    }

    /**
     * 处理图片样式：只保护第一个logo，其他图片完全由CSS处理
     *
     * @param htmlContent HTML内容
     * @return 处理后的HTML内容
     */
    private static String processTableImageStyles(String htmlContent) {
        return protectFirstLogo(htmlContent);
    }

    private static String protectFirstLogo(String htmlContent) {

        Matcher matcher = logoPattern.matcher(htmlContent);

        if (matcher.find()) {
            String matchedSpan = matcher.group(0);

            // 将position:absolute改为position: absolute（加空格），这样CSS选择器匹配不到，但定位效果不变
            String newSpan = matchedSpan.replaceAll(
                    "position:\\s*absolute",
                    "position: absolute");

            log.info("保护第一个logo：在position和absolute之间添加空格，避免CSS选择器匹配");
            return matcher.replaceFirst(newSpan);
        }

        log.info("未找到包含img的position:absolute的span元素");
        return htmlContent;
    }


    /**
     * Excel文件转换
     *
     * @param excelPath      需要被转换的excel全路径带文件名
     * @param uniqueHtmlFile
     * @param tempImageDir
     * @Return void
     */
    public static void excelToHtml(String excelPath, String uniqueHtmlFile, String tempImageDir) {
        excelToHtml(excelPath, uniqueHtmlFile, tempImageDir, false);
    }

    /**
     * Excel文件转换为HTML（支持横向和内容自适应）
     *
     * @param excelPath      需要被转换的excel全路径带文件名
     * @param uniqueHtmlFile 生成的HTML文件路径
     * @param tempImageDir   临时图片目录
     * @param landscape      是否横向打印
     */
    public static void excelToHtml(String excelPath, String uniqueHtmlFile, String tempImageDir, boolean landscape) {
        License license = new License();
        license.setLicense(BizExcelPrintService.PATH_TEMP + "/Aspose.License.xml");
        long old = System.currentTimeMillis();
        try {
            String pdfPath = uniqueHtmlFile;
            Workbook wb = new Workbook(excelPath);
            FileOutputStream fileOS = new FileOutputStream(pdfPath);

            // 遍历所有工作表，设置页面自适应
            for (int i = 0; i < wb.getWorksheets().getCount(); i++) {
                Worksheet worksheet = wb.getWorksheets().get(i);
                PageSetup pageSetup = worksheet.getPageSetup();

                // 设置内容自适应一页宽度
                pageSetup.setFitToPagesWide(1);   // 将所有列缩放到1页宽
                pageSetup.setFitToPagesTall(0);   // 高度不限制，自动分页

                // 设置纸张大小
                pageSetup.setPaperSize(PaperSizeType.PAPER_A_4);

                // 设置页面方向
                if (landscape) {
                    pageSetup.setOrientation(PageOrientationType.LANDSCAPE);
                }
            }

            // 创建 HTML 保存选项
            HtmlSaveOptions options = new HtmlSaveOptions();

            // 设置仅保存第一个工作表
            options.setExportActiveWorksheetOnly(true);
            options.setExportDocumentProperties(false);
            options.setExportWorkbookProperties(false);
            options.setExportWorksheetProperties(false);
            options.setParseHtmlTagInCell(true);
            options.setAttachedFilesDirectory(tempImageDir);
            options.setAttachedFilesUrlPrefix(tempImageDir);

            wb.save(fileOS, options);
            fileOS.close();

            long now = System.currentTimeMillis();
            log.info("EXCEL 转 HTML 共耗时：" + ((now - old) / 1000.0) + "秒");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 还原富文本单元格中被Aspose转义为文本的HTML标签。
     * 业务侧富文本打印值包裹标记div（见 PrintSignatureConstants#RICH_TEXT_MARK），Aspose导出HTML时
     * 单元格内HTML整体按文本转义（ParseHtmlTagInCell 对块级标签不生效）；此处把含标记的文本节点
     * 解析回HTML节点并写回文件，由后续iText渲染字号、颜色、缩进、表格等格式。
     *
     * @param htmlPath Aspose导出的中间HTML文件路径
     */
    public static void restoreRichTextHtml(String htmlPath) {
        try {
            File htmlFile = new File(htmlPath);
            // jsoup的Document与已导入的iText Document同名，按本类既有惯例使用全限定名
            org.jsoup.nodes.Document doc = Jsoup.parse(htmlFile, StandardCharsets.UTF_8.name());
            // 先收集含标记的文本节点，避免遍历过程中修改节点树
            List<TextNode> markNodes = new ArrayList<>();
            for (Element element : doc.body().select("*")) {
                for (TextNode textNode : element.textNodes()) {
                    if (textNode.getWholeText().contains(PrintSignatureConstants.RICH_TEXT_MARK)) {
                        markNodes.add(textNode);
                    }
                }
            }
            for (TextNode markNode : markNodes) {
                // 文本节点内容即业务侧标记包裹的富文本HTML原文，解析为节点后替换原文本节点
                Element wrapper = doc.createElement("div");
                wrapper.html(markNode.getWholeText());
                markNode.replaceWith(wrapper);
            }
            if (!markNodes.isEmpty()) {
                // 空单元格补占位符：iText不为空td/th生成行框，整行行高会塌陷成一条线，追加nbsp与浏览器行为对齐
                for (Element cell : doc.select("." + PrintSignatureConstants.RICH_TEXT_MARK + " td, ."
                        + PrintSignatureConstants.RICH_TEXT_MARK + " th")) {
                    if (!cell.hasText()) {
                        cell.append("&nbsp;");
                    }
                }
                // 编辑器保存的富文本HTML不含表格边框样式（依赖编辑器自身CSS），打印时给标记作用域内的表格补默认网格
                doc.head().append("<style>." + PrintSignatureConstants.RICH_TEXT_MARK + " table { border-collapse: collapse; } "
                        + "." + PrintSignatureConstants.RICH_TEXT_MARK + " th, ."
                        + PrintSignatureConstants.RICH_TEXT_MARK + " td { border: 1px solid #000; padding: 2px 4px; }</style>");
                doc.outputSettings().prettyPrint(false);
                Files.writeString(htmlFile.toPath(), doc.outerHtml(), StandardCharsets.UTF_8);
            }
            // 输出还原结果便于排查线上问题：0说明中间HTML里没有标记文本节点（业务值未带标记或已被拆分）
            log.info("富文本标记还原完成，找到标记文本节点数={}", markNodes.size());
        } catch (Exception e) {
            // 还原失败时按原转义文本输出，不阻断PDF生成
            log.error("还原富文本HTML标签异常，htmlPath={}", htmlPath, e);
        }
    }

    public static void excelToWord(String excelPath) {
        License license = new License();
        license.setLicense("D:\\Aspose.License.xml");
        long old = System.currentTimeMillis();
        try {
            //新建一个pdf文档
            String pdfPath = excelPath.substring(0, excelPath.lastIndexOf(".")) + ".docx";
            //Excel文件数据
            Workbook wb = new Workbook(excelPath);
            FileOutputStream fileOS = new FileOutputStream(pdfPath);
            // 获取第一个工作表
            Worksheet worksheet = wb.getWorksheets().get(0);

            DocxSaveOptions options = new DocxSaveOptions();

            // 创建 HTML 保存选项
            //保存为pdf文件
            wb.save(fileOS, SaveFormat.DOCX);
            fileOS.close();
            //转化用时
            long now = System.currentTimeMillis();
            log.info("EXCEL 转 HTML 共耗时：" + ((now - old) / 1000.0) + "秒");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 填充签章和签名信息
     *
     * @param dest
     * @param outputStream
     * @param signatureMap
     * @throws IOException
     * @throws DocumentException
     */
    public static void signatureAndLogo(String dest, FileOutputStream outputStream, Map<String, String> signatureMap)
            throws IOException, DocumentException {
        // 读
        com.itextpdf.text.pdf.PdfReader reader = new com.itextpdf.text.pdf.PdfReader(new FileInputStream(dest));
        PdfStamper stamper = new PdfStamper(reader, outputStream);
        // 合同专用章
        String contractualOfficialSealKey = PrintSignatureConstants.CONTRACTUAL_OFFICIAL_SEAL;
        String contractualOfficialSealPath = signatureMap.get("contractualOfficialSeal");

        dealContractualOfficialSeal(reader, contractualOfficialSealKey, contractualOfficialSealPath, stamper);


        // 公司专用章
        String companyOfficialSealKey = PrintSignatureConstants.COMPANY_OFFICIAL_SEAL;
        String companyOfficialSealPath = signatureMap.get("companyOfficialSeal");

        dealCompanyOfficialSeal(reader, companyOfficialSealKey, companyOfficialSealPath, stamper);


        // 公司页眉logo
        String headerLogoKey = PrintSignatureConstants.HEADER_LOGO;
        String headerLogoPath = signatureMap.get("headerLogo");
        // 处理页眉logo 获取关键词坐标
        float[] xyz1 = PdfUtils.getKeyWords(reader, headerLogoKey);
        if (xyz1 != null && CharSequenceUtil.isNotBlank(headerLogoPath)) {
            log.info("has2");
            log.info("x：" + xyz1[0]);
            log.info("y：" + xyz1[1]);
            log.info("页码：" + xyz1[2]);
            try {
                // 将印章图片放在pdf文件的第？页
                PdfContentByte over1 = stamper.getOverContent((int) xyz1[2]);
                // 需要插入的图片
                Image contractSealImg1 = Image.getInstance(headerLogoPath);
                // 保存状态
                over1.saveState();
                // 图片处理
                PdfGState pdfGState1 = new PdfGState();
                // 给图片设置透明度，一般不需要
                pdfGState1.setFillOpacity(0.8F);
                over1.setGState(pdfGState1);
                // 设置图片位置
                contractSealImg1.setAbsolutePosition(xyz1[0] - 30, xyz1[1] - 20);
                // 设置图片大小
                contractSealImg1.scaleAbsolute(100, 40);
                // 将图片添加到pdf文件
                over1.addImage(contractSealImg1);
                over1.restoreState();
            } catch (IOException | DocumentException e) {
                log.error("插入页眉logo失败", e);
            }
        }
        signatureMap.forEach((personSignatureKey, v) -> {
            if (!personSignatureKey.startsWith("PERSON_SIGNATURE")
                    && !personSignatureKey.startsWith(PrintSignatureConstants.CUSTOM_SIGNATURE)
                    && !personSignatureKey.startsWith(PrintSignatureConstants.CREATOR_PREFIX)) {
                return;
            }
            // 处理个人电子签章 获取关键词坐标
            String personSignaturePath = signatureMap.get(personSignatureKey);

            float[] xyz3 = PdfUtils.getKeyWords(reader, personSignatureKey);
            log.info("坐标信息：{}, 电子签章信息：{}，坐标位置：{}", personSignatureKey, personSignaturePath, xyz3);
            if (CharSequenceUtil.isNotBlank(personSignaturePath) && xyz3 != null) {
                // 将印章图片放在pdf文件的第？页
                PdfContentByte over1 = stamper.getOverContent((int) xyz3[2]);
                // 需要插入的图片
                try {
                    Image contractSealImg = Image.getInstance(personSignaturePath);
                    // 保存状态
                    over1.saveState();
                    // 图片处理
                    PdfGState pdfGState1 = new PdfGState();
                    // 给图片设置透明度，一般不需要
                    pdfGState1.setFillOpacity(0.8F);
                    over1.setGState(pdfGState1);
                    // 设置图片位置
                    contractSealImg.setAbsolutePosition(xyz3[0] - 10, xyz3[1] - 10);
                    // 设置图片大小
                    contractSealImg.scaleAbsolute(75, 25);
                    // 将图片添加到pdf文件
                    over1.addImage(contractSealImg);
                    // 制单人电子签名较浅 覆盖一张图片
                    if (personSignatureKey.startsWith(PrintSignatureConstants.CREATOR_PREFIX)) {
                        over1.addImage(contractSealImg);
                    }
                    over1.restoreState();
                } catch (IOException | DocumentException e) {
                    log.error("signatureAndLogo deal personSignature exception ", e);
                }
            }
        });
        stamper.setFormFlattening(true);
        // 关闭流
        stamper.close();
        reader.close();
        outputStream.close();
    }

    private static void dealCompanyOfficialSeal(com.itextpdf.text.pdf.PdfReader reader, String companyOfficialSealKey, String companyOfficialSealPath, PdfStamper stamper) {
        //  处理合同专用章 获取关键词坐标
        float[] xyzCompany = PdfUtils.getKeyWords(reader, companyOfficialSealKey);
        if (xyzCompany != null && CharSequenceUtil.isNotBlank(companyOfficialSealPath)) {
            log.info("has1");
            log.info("x：" + xyzCompany[0]);
            log.info("y：" + xyzCompany[1]);
            log.info("页码：" + xyzCompany[2]);
            try {
                // 将印章图片放在pdf文件的第？页
                PdfContentByte over = stamper.getOverContent((int) xyzCompany[2]);
                // 需要插入的图片
                Image contractSealImg = Image.getInstance(companyOfficialSealPath);
                // 保存状态
                over.saveState();
                // 图片处理
                PdfGState pdfGState = new PdfGState();
                // 给图片设置透明度，一般不需要
                pdfGState.setFillOpacity(0.8F);
                over.setGState(pdfGState);
                // 此处处理签章刚好在第二页的最上方超出时
                float absoluteY = com.itextpdf.text.PageSize.A4.getHeight() - xyzCompany[1] < 100 ?
                        com.itextpdf.text.PageSize.A4.getHeight() - 100 : xyzCompany[1] - 50;
                // 设置图片位置
                contractSealImg.setAbsolutePosition(xyzCompany[0], absoluteY);
                // 设置图片大小
                contractSealImg.scaleAbsolute(100, 100);
                // 将图片添加到pdf文件
                over.addImage(contractSealImg);
                over.restoreState();
            } catch (IOException | DocumentException e) {
                log.error("填充签章和签名信息失败", e);
            }
        }
    }

    private static void dealContractualOfficialSeal(com.itextpdf.text.pdf.PdfReader reader, String contractualOfficialSealKey, String contractualOfficialSealPath, PdfStamper stamper) {
        //  处理合同专用章 获取关键词坐标
        float[] xyz = PdfUtils.getKeyWords(reader, contractualOfficialSealKey);
        if (xyz != null && CharSequenceUtil.isNotBlank(contractualOfficialSealPath)) {
            log.info("has1");
            log.info("x：" + xyz[0]);
            log.info("y：" + xyz[1]);
            log.info("页码：" + xyz[2]);
            try {
                // 将印章图片放在pdf文件的第？页
                PdfContentByte over = stamper.getOverContent((int) xyz[2]);
                // 需要插入的图片
                Image contractSealImg = Image.getInstance(contractualOfficialSealPath);
                // 保存状态
                over.saveState();
                // 图片处理
                PdfGState pdfGState = new PdfGState();
                // 给图片设置透明度，一般不需要
                pdfGState.setFillOpacity(0.8F);
                over.setGState(pdfGState);
                // 此处处理签章刚好在第二页的最上方超出时
                float absoluteY = com.itextpdf.text.PageSize.A4.getHeight() - xyz[1] < 100 ?
                        com.itextpdf.text.PageSize.A4.getHeight() - 100 : xyz[1] - 50;
                // 设置图片位置
                contractSealImg.setAbsolutePosition(xyz[0], absoluteY);
                // 设置图片大小
                contractSealImg.scaleAbsolute(100, 100);
                // 将图片添加到pdf文件
                over.addImage(contractSealImg);
                over.restoreState();
            } catch (IOException | DocumentException e) {
                log.error("填充签章和签名信息失败", e);
            }
        }
    }

    /**
     * Excel文件转换
     *
     * @param excelPath     需要被转换的excel全路径带文件名
     * @param uniquePdfFile
     * @Return 转换后的excel全路径
     */
    public static String excelToPdf(String excelPath, List<Picture> pictures, String uniquePdfFile) {
        return excelToPdf(excelPath, pictures, uniquePdfFile, false);
    }

    /**
     * Excel文件转换（支持横向打印）
     *
     * @param excelPath     需要被转换的excel全路径带文件名
     * @param pictures      图片列表
     * @param uniquePdfFile 输出PDF文件路径
     * @param landscape     是否横向打印
     * @Return 转换后的excel全路径
     */
    public static String excelToPdf(String excelPath, List<Picture> pictures, String uniquePdfFile, boolean landscape) {
        License license = new License();
        license.setLicense(BizExcelPrintService.PATH_TEMP + "/Aspose.License.xml");
        long old = System.currentTimeMillis();

        //获取当前java运行
        String os = System.getProperty("os.name");
        //当前环境：linux系统
        if (os != null && os.toLowerCase().startsWith("linux")) {
            //apose在linux服务器上生成pdf，内容乱码问题，解决代码：将windows的字体上传到linux，取linux上的字体列表
            FontSettings fontSettings = FontSettings.getDefaultInstance();
            fontSettings.setFontsFolder(File.separator + "usr"
                    + File.separator + "share" + File.separator + "fonts" + File.separator, true);
            log.info("excel2pdf_linux环境加载字体包");
        }
        //新建一个pdf文档
        String pdfPath = uniquePdfFile;
        try (FileOutputStream fileOS = new FileOutputStream(pdfPath)) {
            //Excel文件数据
            Workbook wb = new Workbook(excelPath);
            // 遍历工作簿中的每个工作表
            for (int i = 0; i < wb.getWorksheets().getCount(); i++) {
                // 获取第一个工作表
                Worksheet worksheet = wb.getWorksheets().get(i);

                // 获取页面设置对象
                PageSetup pageSetup = worksheet.getPageSetup();

                // 设置纸张 大小（例如A4）
                pageSetup.setPaperSize(PaperSizeType.PAPER_A_4);

                // 设置页面方向
                if (landscape) {
                    pageSetup.setOrientation(PageOrientationType.LANDSCAPE);
                }

                // 获取第一个工作表中的图片
                if (i == NumberConstants.ZERO) {
                    // 获取工作表中的图片
                    PictureCollection pics = worksheet.getPictures();
                    if (CollUtil.isNotEmpty(pics)) {
                        for (Object picture : pics) {
                            if (picture instanceof Picture pic) {
                                pictures.add(pic);
                            }
                        }
                    }
                }
            }

            PdfSaveOptions pdfOptions = new PdfSaveOptions();

            // 设置每个工作表转换为一个PDF页面
            pdfOptions.setOnePagePerSheet(true);
            //保存为pdf文件
            wb.save(fileOS, pdfOptions);

            //转化用时
            long now = System.currentTimeMillis();
            log.info("EXCEL 转 Pdf 共耗时：" + ((now - old) / 1000.0) + "秒");

            return pdfPath;
        } catch (Exception e) {
            log.error("Excel transform to Pdf error:" + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }

    private static void insertPicture(Document document, Picture picture) {
        try {
            byte[] data = picture.getData();
            ImageData imageData = ImageDataFactory.create(data);
            com.itextpdf.layout.element.Image image = new com.itextpdf.layout.element.Image(imageData);

            // 获取图片原始宽高
            float originalWidth = picture.getWidth();
            float originalHeight = picture.getHeight();

            // 计算缩放比例
            float scale = 0.8f;

            // 应用缩放比例
            float scaledWidth = originalWidth * scale;
            float scaledHeight = originalHeight * scale;

            // 设置图片位置，确保图片不会超出页面边界
            float x = document.getLeftMargin() + picture.getX() * scale;
            float y = PageSize.A4.getHeight() - document.getTopMargin() - (picture.getY() * scale + scaledHeight);


            // 设置图片位置和大小
            image.setFixedPosition(x, y + 20);
            image.scaleToFit(scaledWidth, scaledHeight);

            // 添加图片到文档
            document.add(image);

        } catch (Exception e) {
            log.error("插入图片失败: {}", e.getMessage());
            e.printStackTrace();
        }
    }

    public static void convertToPdf(String htmlFile, String fontPath, String pdfPath, String pdf2Path, List<Picture> pictures, boolean landscape) {
        try {
            // 读取HTML内容
            String htmlContent = Files.readString(new File(htmlFile).toPath(), StandardCharsets.UTF_8);

            // 添加CSS样式使表格内容自适应页面宽度
            // 下边距由5mm调整为12mm：页码由ItextfenyeUtils统一绘制在离页底约3.5~6.7mm处，
            // 多页满内容时HTML内容最低只到5mm会与页码重叠，预留底部空间避免交叠
            String autoFitStyle = "<style type=\"text/css\">\n" +
                    "@page { size: A4 " + (landscape ? "landscape" : "portrait") + "; margin: 5mm 5mm 12mm 5mm; }\n" +
                    "html, body { width: 100%; margin: 0; padding: 0; }\n" +
                    "table { width: 100% !important; max-width: 100% !important; table-layout: fixed; border-collapse: collapse; }\n" +
                    "td, th { word-wrap: break-word; overflow-wrap: break-word; }\n" +
                    "</style>\n";

            // 在<head>标签中插入样式
            if (htmlContent.contains("</head>")) {
                htmlContent = htmlContent.replace("</head>", autoFitStyle + "</head>");
            } else {
                htmlContent = autoFitStyle + htmlContent;
            }

            // 处理tr高度
            htmlContent = processTrHeight(htmlContent);

            // 使用修改后的HTML内容转换
            try (InputStream htmlStream = new ByteArrayInputStream(htmlContent.getBytes(StandardCharsets.UTF_8))) {
                ConverterProperties props = new ConverterProperties();

                // 字体配置（重点修改部分）
                FontProvider fontProvider = new FontProvider();

                // 1. 添加系统字体（解决中文乱码）
                if (StringUtils.isNotBlank(fontPath)) {
                    log.info("设置的字体" + fontPath);
                    PdfFont microsoft = PdfFontFactory.createFont(fontPath, PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
                    fontProvider.addFont(microsoft.getFontProgram(), PdfEncodings.IDENTITY_H);
                }
                // 2. 显式注册Calibri常规与粗体，避免模板中加粗英文(标题/表头等)因匹配不到
                //    Calibri而被iText兜底替换成其他字体(如Linux服务器上常见的Comfortaa-Bold)
                try {
                    fontProvider.addFont(PdfFontFactory.createFont(BizExcelPrintService.PATH_TEMP + File.separator + "calibri.ttf",
                            PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED).getFontProgram(), PdfEncodings.IDENTITY_H);
                    fontProvider.addFont(PdfFontFactory.createFont(BizExcelPrintService.PATH_TEMP + File.separator + "calibrib.ttf",
                            PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED).getFontProgram(), PdfEncodings.IDENTITY_H);
                } catch (Exception e) {
                    // 字体缺失时不阻断PDF生成，但告警便于排查兜底字体问题
                    log.warn("注册Calibri字体失败，若模板中存在Calibri加粗文本，PDF中可能被替换为其他字体：{}", e.getMessage());
                }
                // 3. 添加系统字体（兜底）
                fontProvider.addSystemFonts();

                // 4. 设置默认字体族（重要！）
                props.setFontProvider(fontProvider);

                // 创建PDF文档
                PdfWriter writer = new PdfWriter(pdfPath);
                PdfDocument pdf = new PdfDocument(writer);
                // 根据参数设置页面方向：landscape=true为横向，false为竖向
                if (landscape) {
                    pdf.setDefaultPageSize(PageSize.A4.rotate());
                } else {
                    pdf.setDefaultPageSize(PageSize.A4);
                }

                // 转换文档
                HtmlConverter.convertToPdf(htmlStream, pdf, props);

                // 添加独立图片
//            insertImagesIntoPdf(pdf2Path, pdfPath, pictures);
//            if(!BooleanUtil.isTrue(pdfContainsImagesFlag)){
//            }

                log.info("PDF转换成功: {}", pdfPath);
            }
        } catch (IOException e) {
            throw new RuntimeException("PDF转换失败: " + e.getMessage(), e);
        }
    }

    private static void insertImagesIntoPdf(String inputPdfPath, String outputPdfPath, List<Picture> pictures) throws IOException {
        com.itextpdf.text.pdf.PdfReader readerKey = new com.itextpdf.text.pdf.PdfReader(new FileInputStream(inputPdfPath));
        float[] xyz1 = PdfUtils.getKeyWords(readerKey, PrintSignatureConstants.HEADER_LOGO);
        if (pictures == null || pictures.isEmpty() || xyz1 != null) {
            try {
                // 如果没有图片，直接复制文件，或者有Header_logo，则复制文件
                Files.copy(new File(inputPdfPath).toPath(),
                        new File(outputPdfPath).toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException e) {
                throw new RuntimeException("复制PDF文件失败: " + e.getMessage(), e);
            }
        }

        try (PdfReader reader = new PdfReader(inputPdfPath);
             PdfWriter writer = new PdfWriter(outputPdfPath);
             PdfDocument pdfDoc = new PdfDocument(reader, writer)) {

            Document document = new Document(pdfDoc);

            // 插入所有图片
            for (Picture picture : pictures) {
                insertPicture(document, picture);
            }

            document.close();

        } catch (Exception e) {
            throw new RuntimeException("插入图片失败: " + e.getMessage(), e);
        }
    }

    /**
     * html转pdf
     *
     * @param inputStream  输入流
     * @param waterMark    水印
     * @param fontPath     字体路径，ttc后缀的字体需要添加<b>,0<b/>
     * @param outputStream 输出流
     * @date : 2022/11/15 14:07
     */
    public static void convertToPdf(InputStream inputStream,
                                    String waterMark, String fontPath, OutputStream outputStream) throws IOException {

        PdfWriter pdfWriter = new PdfWriter(outputStream);
        PdfDocument pdfDocument = new PdfDocument(pdfWriter);
        //设置为A4大小
        pdfDocument.setDefaultPageSize(PageSize.A4);
        //添加水印
//        pdfDocument.addEventHandler(PdfDocumentEvent.END_PAGE, new WaterMarkEventHandler(waterMark));
//        pdfDocument.addEventHandler(PdfDocumentEvent.END_PAGE, new WaterMarkEventHandler());

        //添加中文字体支持
        ConverterProperties properties = new ConverterProperties();
        FontProvider fontProvider = new FontProvider();

        //        设置字体
        /*PdfFont sysFont = PdfFontFactory.createFont("STSongStd-Light", "UniGB-UCS2-H", false);
        fontProvider.addFont(sysFont.getFontProgram(), "UniGB-UCS2-H");*/

        //添加自定义字体，例如微软雅黑
        if (StringUtils.isNotBlank(fontPath)) {
            PdfFont microsoft = PdfFontFactory.createFont(fontPath, PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_NOT_EMBEDDED);
            fontProvider.addFont(microsoft.getFontProgram(), PdfEncodings.IDENTITY_H);
        }

        properties.setFontProvider(fontProvider);

        //        读取Html文件流，查找出当中的&nbsp;或出现类似的符号空格字符
        inputStream = readInputStrem(inputStream);
        if (inputStream != null) {
            //        生成pdf文档
            HtmlConverter.convertToPdf(inputStream, pdfDocument, properties);
            pdfWriter.close();
            pdfDocument.close();
        } else {
            log.info("转换失败！");
        }
    }

    //content为html模板填充后的html字符串数据  outpath为目标文件输出地址全路径
    public static boolean html2Pdf(String content, String outPath) {
        try {
            ConverterProperties converterProperties = new ConverterProperties();
            converterProperties.setCharset("UTF-8");
            FontProvider fontProvider = new FontProvider();
            fontProvider.addSystemFonts();
            converterProperties.setFontProvider(fontProvider);
            //关键合并
            PdfDocument temp = new PdfDocument(new PdfWriter(new FileOutputStream(outPath)));
            //根据数据最多的情况 调整合适大小
            temp.setDefaultPageSize(PageSize.A0);
            HtmlConverter.convertToPdf(content, temp, converterProperties);
            String ta = outPath.substring(0, outPath.lastIndexOf('.')) + "new.pdf";
            //转图片
            //Pdf2Png.pdfFileToImage(file,ta,a);
            //2页合并一页
            //Pdf2Png.mergeTwoPagesIntoOne(outPath,ta);
            //整体缩放pdf
            String shrunkenPath = ta;
            PdfWriter pdfWriter = new PdfWriter(shrunkenPath);
            PdfDocument shrunkenDocument = new PdfDocument(pdfWriter);
            String originalPath = outPath;
            PdfReader pdfReader = new PdfReader(originalPath);
            PdfDocument originalDocument = new PdfDocument(pdfReader);
            PdfPage orignalPage = originalDocument.getPage(1);
            Rectangle originalPDFSizes = orignalPage.getPageSize();
            PdfPage emptyPage = shrunkenDocument.addNewPage();
            Rectangle emptyPDFsizes = emptyPage.getPageSize();
            double width = emptyPDFsizes.getWidth() / originalPDFSizes.getWidth();
            double height = emptyPDFsizes.getHeight() / originalPDFSizes.getHeight();
            double newWidth = width / 2;
            double newHeight = height / 2;
            AffineTransform affineTransform = AffineTransform.getScaleInstance(newWidth, newHeight);
            PdfCanvas canvas = new PdfCanvas(emptyPage);
            canvas.concatMatrix(affineTransform);
            PdfFormXObject pageCopy = orignalPage.copyAsFormXObject(shrunkenDocument);
            canvas.addXObjectAt(pageCopy, (float) newWidth, (float) newHeight);
            Document doc = new Document(shrunkenDocument);
            doc.close();
            originalDocument.close();
        } catch (Exception e) {
            System.out.println("生成模板内容失败,{}" + e);
            return false;
        }
        return true;
    }

    private static String readInputStremString(InputStream inputStream) {
        // 定义一些特殊字符的正则表达式 如：
        String re = "\\&[a-zA-Z]{1,10};";
        String htmlNbsp = "&nbsp;";
        try {
            //<1>创建字节数组输出流，用来输出读取到的内容
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            //<2>创建缓存大小
            byte[] buffer = new byte[1024]; // 1KB
            //每次读取到内容的长度
            int len;
            //<3>开始读取输入流中的内容
            while ((len = inputStream.read(buffer)) != -1) { //当等于-1说明没有数据可以读取了
                baos.write(buffer, 0, len);   //把读取到的内容写到输出流中
            }
            //<4> 把字节数组转换为字符串
            String content = baos.toString();
            //<5>关闭输入流和输出流
            //            inputStream.close();
            baos.close();
            //            log.info("读取的内容：{}", content);
            //            判断HTML内容是否具有HTML的特殊字符标记
            Pattern compile = Pattern.compile(re, Pattern.CASE_INSENSITIVE);
            Matcher matcher = compile.matcher(content);
            String replaceAll = matcher.replaceAll(matchResult -> {
                if (htmlNbsp.equals(matchResult.group())) {
                    return matchResult.group(); // 如果匹配的是&nbsp;，则保留它
                } else {
                    return StringUtils.EMPTY; // 否则替换为空字符串
                }
            });
            //            log.info("替换后的内容：{}", replaceAll);
            //            将字符串转化为输入流返回
            //<6>返回结果
            return replaceAll;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("错误信息：{}" + e.getMessage());
            return null;
        }
    }

    /**
     * 读取HTML 流文件，并查询当中的&nbsp;或类似符号直接替换为空格
     *
     * @param inputStream
     * @return
     */
    private static InputStream readInputStrem(InputStream inputStream) {
        // 定义一些特殊字符的正则表达式 如：
        String re = "\\&[a-zA-Z]{1,10};";
        try {
            //<1>创建字节数组输出流，用来输出读取到的内容
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            //<2>创建缓存大小
            byte[] buffer = new byte[1024]; // 1KB
            //每次读取到内容的长度
            int len;
            //<3>开始读取输入流中的内容
            while ((len = inputStream.read(buffer)) != -1) { //当等于-1说明没有数据可以读取了
                baos.write(buffer, 0, len);   //把读取到的内容写到输出流中
            }
            //<4> 把字节数组转换为字符串
            String content = baos.toString();
            //<5>关闭输入流和输出流
            //            inputStream.close();
            baos.close();
            //            log.info("读取的内容：{}", content);
            //            判断HTML内容是否具有HTML的特殊字符标记
            Pattern compile = Pattern.compile(re, Pattern.CASE_INSENSITIVE);
            Matcher matcher = compile.matcher(content);
            String replaceAll = matcher.replaceAll("");

            // 处理tr高度
            replaceAll = processTrHeight(replaceAll);

            //            log.info("替换后的内容：{}", replaceAll);
            //            将字符串转化为输入流返回
            InputStream stringStream = getStringStream(replaceAll);
            //<6>返回结果
            return stringStream;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("错误信息：{}" + e.getMessage());
            return null;
        }
    }

    /**
     * 将一个字符串转化为输入流
     *
     * @param sInputString 字符串
     * @return
     */
    public static InputStream getStringStream(String sInputString) {
        if (sInputString != null && !sInputString.trim().equals("")) {
            try {
                ByteArrayInputStream tInputStringStream = new ByteArrayInputStream(sInputString.getBytes());
                return tInputStringStream;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    public static String convertToChineseCurrency1(double amount) {
        // 定义金额单位
        String[] unit = {"零", "壹", "贰", "叁", "肆", "伍", "陆", "柒", "捌", "玖"};
        // 定义金额单位对应的金额位
        String[] unit1 = {"元", "拾", "佰", "仟", "万", "拾", "佰", "仟", "亿", "拾", "佰", "仟"};
        // 定义金额单位对应的金额位
        String[] unit2 = {"整", "分"};

        // 确保金额为正数
        if (amount < 0) {
            throw new IllegalArgumentException("金额不能为负数");
        }

        // 转换为字符串，并保留两位小数
        String strAmount = String.format("%.2f", amount);
        String integerPart = strAmount.split("\\.")[0];
        String decimalPart = strAmount.split("\\.")[1];

        // 转换整数部分
        StringBuilder integerBuilder = new StringBuilder();
        for (int i = integerPart.length() - 1; i >= 0; i--) {
            integerBuilder.append(unit[Integer.parseInt(integerPart.substring(i, i + 1))]);
            if (i % 4 == 0 && i != 0) {
                integerBuilder.append(unit1[(i / 4)]);
            }
        }
        String integerStr = integerBuilder.reverse().toString();

        // 转换小数部分
        StringBuilder decimalBuilder = new StringBuilder();
        for (int i = 0; i < decimalPart.length(); i++) {
            decimalBuilder.append(unit[Integer.parseInt(decimalPart.substring(i, i + 1))]);
        }

        // 拼接整数部分和小数部分
        String result = integerStr +
                unit1[(integerPart.length() / 4)] +
                decimalBuilder +
                unit2[0] +
                unit2[1];

        return result;
    }

    /**
     * 金额小数点保留两位小数处理
     *
     * @param amount 订单金额
     * @return 保留两位小数金额
     */
    public static String convertToChinese(BigDecimal amount) {
        if (Objects.isNull(amount)) {
            return StringUtils.EMPTY;
        }
        return convertToChineseCurrency(amount.setScale(NumberConstants.TWO, RoundingMode.HALF_UP));
    }

    /**
     * 将金额（整数部分等于或少于 12 位，小数部分 2 位）转换为中文大写形式.
     *
     * @param amountD 金额数字
     * @return 中文大写
     * @throws IllegalArgumentException
     */
    public static String convertToChineseCurrency(BigDecimal amountD) throws IllegalArgumentException {
        String amount = String.valueOf(amountD);
        // 去掉分隔符
        amount = amount.replace(",", "").trim();

        // 验证金额正确性
        if (amount.equals("0.00")) {
            return "零元";
        }
        Matcher matcher = AMOUNT_PATTERN.matcher(amount);
        if (!matcher.find()) {
            log.error("amount {}", amount);
            throw new IllegalArgumentException("输入金额有误.");
        }

        String integer = matcher.group(1); // 整数部分
        String fraction = matcher.group(2); // 小数部分

        String result = "";
        if (!integer.equals("0")) {
            result += integer2rmb(integer) + UNITS[0]; // 整数部分
        }
        if (fraction != null) {
            if (fraction.equals("00")) {
                result += UNITS[3]; // 添加[整]
            } else if (fraction.startsWith("0") && integer.equals("0")) {
                result += fraction2rmb(fraction).substring(1); // 去掉分前面的[零]
            } else {
                result += fraction2rmb(fraction); // 小数部分
            }
        }

        return result;
    }

    // 将金额小数部分转换为中文大写
    private static String fraction2rmb(String fraction) {
        char jiao = fraction.charAt(0); // 角
        char fen = fraction.charAt(1); // 分
        return (RMB_NUMS[jiao - '0'] + (jiao > '0' ? UNITS[1] : ""))
                + (fen > '0' ? RMB_NUMS[fen - '0'] + UNITS[2] : "");
    }

    // 将金额整数部分转换为中文大写
    private static String integer2rmb(String integer) {
        StringBuilder buffer = new StringBuilder();
        // 从个位数开始转换
        int i, j;
        for (i = integer.length() - 1, j = 0; i >= 0; i--, j++) {
            char n = integer.charAt(i);
            if (n == '0') {
                // 当 n 是 0 且 n 的右边一位不是 0 时，插入[零]
                if (i < integer.length() - 1 && integer.charAt(i + 1) != '0') {
                    buffer.append(RMB_NUMS[0]);
                }
                // 插入[万]或者[亿]
                if (j % 4 == 0) {
                    if (i > 0 && integer.charAt(i - 1) != '0' || i > 1 && integer.charAt(i - 2) != '0'
                            || i > 2 && integer.charAt(i - 3) != '0') {
                        buffer.append(U2[j / 4]);
                    }
                }
            } else {
                if (j % 4 == 0) {
                    buffer.append(U2[j / 4]); // 插入[万]或者[亿]
                }
                buffer.append(U1[j % 4]); // 插入[拾]、[佰]或[仟]
                buffer.append(RMB_NUMS[n - '0']); // 插入数字
            }
        }
        return buffer.reverse().toString();
    }

    //将金额转化为要求的格式
    private static String amountInt(String amount) {
        if (amount.contains(".")) {
            return amount;
        } else {
            amount = amount + ".00";
            return amount;
        }
    }

    /**
     * 处理tr的height样式，解决转pdf行高不生效问题
     */
    private static String processTrHeight(String html) {
        try {
            org.jsoup.nodes.Document doc = Jsoup.parse(html);
            // 配置输出设置，避免转义太多字符，虽然iText通常能处理
            doc.outputSettings().syntax(org.jsoup.nodes.Document.OutputSettings.Syntax.xml);

            Elements rows = doc.select("tr");
            for (Element row : rows) {
                String style = row.attr("style");
                String heightCSS = "";
                // 优先从style中获取
                if (style != null && style.contains("height:")) {
                    int start = style.indexOf("height:");
                    int end = style.indexOf(";", start);
                    if (end == -1) {
                        end = style.length();
                    }
                    heightCSS = style.substring(start, end).trim();
                }
                // 其次从height属性获取
                if ((heightCSS == null || heightCSS.isEmpty()) && row.hasAttr("height")) {
                    String h = row.attr("height");
                    if (StringUtils.isNotBlank(h)) {
                        // 简单判断是否纯数字 (px)
                        if (h.matches("^\\d+(\\.\\d+)?$")) {
                            heightCSS = "height:" + h + "px";
                        } else {
                            heightCSS = "height:" + h;
                        }
                    }
                }

                if (StringUtils.isNotBlank(heightCSS)) {
                    for (Element cell : row.children()) {
                        // 只处理td和th
                        if (cell.tagName().equalsIgnoreCase("td") || cell.tagName().equalsIgnoreCase("th")) {
                            // 如果单元格本身没有显式设置高度，则继承行的
                            // 检查style中的height
                            boolean hasStyleHeight = cell.hasAttr("style") && cell.attr("style").contains("height:");
                            // 检查height属性
                            boolean hasAttrHeight = cell.hasAttr("height");

                            if (!hasStyleHeight && !hasAttrHeight) {
                                String cellStyle = cell.attr("style");
                                String newStyle = (StringUtils.isBlank(cellStyle) ? "" : cellStyle) +
                                        (StringUtils.isNotBlank(cellStyle) && !cellStyle.endsWith(";") ? ";" : "") +
                                        heightCSS;
                                cell.attr("style", newStyle);
                            }
                        }
                    }
                }
            }
            return doc.outerHtml();
        } catch (Exception e) {
            log.error("处理tr高度异常", e);
            return html;
        }
    }
}
