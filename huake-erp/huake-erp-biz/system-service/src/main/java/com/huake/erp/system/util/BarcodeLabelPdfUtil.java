package com.huake.erp.system.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.draw.LineSeparator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletResponse;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 条码标签 PDF 打印工具：zxing 按码制生成条码图片，iText 渲染 5cm 宽标签 PDF。
 * 供产品条码（business-service）与仓库/仓位位置条码（system-service）打印下载共用。
 *
 * @author 杨海生
 * @since 2026-08-17
 */
@Slf4j
public final class BarcodeLabelPdfUtil {

    /** 标签宽度 5cm（1cm = 28.35pt） */
    private static final float LABEL_WIDTH_PT = 5f * 28.35f;

    /** 页面边距（pt） */
    private static final float MARGIN_PT = 10f;

    /** 标签内容行距（pt）：条码号、名称行与图片后换行共用 */
    private static final float LABEL_LEADING_PT = 12f;

    /** 标签间分隔块（换行 + 虚线 + 换行）的保守高度预留（pt） */
    private static final float SEPARATOR_RESERVE_PT = 40f;

    /** 条码号字号（pt） */
    private static final float BARCODE_FONT_SIZE_PT = 9f;

    /** 名称行字号（pt） */
    private static final float NAME_FONT_SIZE_PT = 10f;

    /** 条码图片渲染像素宽度 */
    private static final int BARCODE_IMAGE_WIDTH_PX = 800;

    /** 条码图片渲染像素高度 */
    private static final int BARCODE_IMAGE_HEIGHT_PX = 100;

    /** 条码图片在标签内的最大高度（pt） */
    private static final float BARCODE_IMAGE_MAX_HEIGHT_PT = 40f;

    /** 工作目录宋体字体路径（Windows 部署环境优先） */
    private static final String WINDOWS_FONTS_SIMSUN_TTC_0 =
            System.getProperty("user.dir") + File.separator + "simsun.ttc,0";

    /** 类路径中文字体兜底路径 */
    private static final String CLASSPATH_FONT_PATH = "/fonts/MSYH.TTC";

    private BarcodeLabelPdfUtil() {
    }

    /**
     * 渲染条码标签 PDF 并写入响应输出流。
     * <p>标签版式从上到下：条码图片 → 条码号 → 名称文本行；面向一卷条码专用纸连续打印，
     * 标签纵向排列、标签间灰色虚线分隔供裁切；按剩余空间动态分页——渲染每张标签前估算其高度，
     * 当前页放不下时才换页，铺满整页，单张标签不主动拆页。
     * 生成失败时抛出导出异常，由调用方在设置响应头之前完成数据校验，避免错误 JSON 被当作 PDF 下发。</p>
     *
     * @param response HTTP 响应
     * @param fileName 下载文件名（不含中文，避免响应头编码问题）
     * @param rows     标签行集合，顺序即打印顺序
     */
    public static void writeLabelPdf(HttpServletResponse response, String fileName, List<BarcodeLabelRow> rows) {
        // 1. 设置响应头并创建 5cm 宽标签文档（页面高度沿用 A4）
        try {
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "attachment; filename=" + fileName);
            Document document = new Document(
                    new Rectangle(LABEL_WIDTH_PT + MARGIN_PT * 2, PageSize.A4.getHeight()),
                    MARGIN_PT, MARGIN_PT, MARGIN_PT, MARGIN_PT);
            PdfWriter writer = PdfWriter.getInstance(document, response.getOutputStream());
            document.open();

            // 2. 加载中文字体（三级回退）并构建条码号、名称行字体
            BaseFont baseFont = createChineseBaseFont();
            Font barcodeFont = new Font(baseFont, BARCODE_FONT_SIZE_PT, Font.BOLD);
            Font nameFont = new Font(baseFont, NAME_FONT_SIZE_PT, Font.NORMAL);

            // 3. 逐条渲染标签：当前页剩余空间不足时换页，否则以虚线分隔后继续排
            LineSeparator dottedLine = buildDottedLine();
            int labelCount = 0;
            for (BarcodeLabelRow row : rows) {
                Image image = createBarcodeImage(row.getBarcodeContent(), row.getBarcodeFormat());
                if (labelCount > 0) {
                    if (needNewPage(writer, document, estimateLabelHeightPt(row, image, baseFont))) {
                        document.newPage();
                    } else {
                        document.add(Chunk.NEWLINE);
                        document.add(dottedLine);
                        document.add(Chunk.NEWLINE);
                    }
                }
                labelCount++;
                writeLabel(document, row, image, barcodeFont, nameFont);
            }
            document.close();
            writer.close();
        } catch (Exception e) {
            log.error("生成条码标签PDF失败", e);
            throw new ServiceException(CommonErrorCode.EXPORT_ERROR, "生成条码标签PDF失败");
        }
    }

    /**
     * 判断当前页剩余空间是否放不下下一张标签（含分隔块预留）。
     *
     * @param writer       PDF 写出器，用于读取当前纵向位置
     * @param document     PDF 文档，用于读取下边距
     * @param labelHeight 下一张标签的估算高度（pt）
     * @return true 表示需要换页
     */
    private static boolean needNewPage(PdfWriter writer, Document document, float labelHeight) {
        float remainingPt = writer.getVerticalPosition(true) - document.bottom();
        return remainingPt < labelHeight + SEPARATOR_RESERVE_PT;
    }

    /**
     * 估算单张标签渲染高度：条码图片 + 条码号一行 + 名称行（按标签宽度估算自动换行行数）。
     * <p>用于动态分页判断，按行距 12pt 累加，宁可略高导致提前换页，也不让标签溢出页底。</p>
     *
     * @param row      标签行
     * @param image    已渲染的条码图片（渲染失败时为 null）
     * @param baseFont 中文字体，用于测量名称行宽度
     * @return 标签估算高度（pt）
     */
    private static float estimateLabelHeightPt(BarcodeLabelRow row, Image image, BaseFont baseFont) {
        float height = 0f;
        if (image != null) {
            // 条码图片后跟一个换行
            height += image.getScaledHeight() + LABEL_LEADING_PT;
        }
        if (StringUtils.isNotBlank(row.getBarcodeContent())) {
            // 条码号一行及其段后间距
            height += LABEL_LEADING_PT + 2f;
        }
        if (row.getNameLines() != null) {
            for (String line : row.getNameLines()) {
                if (StringUtils.isBlank(line)) {
                    continue;
                }
                height += countWrappedLines(line, baseFont) * LABEL_LEADING_PT;
            }
        }
        return height;
    }

    /**
     * 按标签宽度估算文本行自动换行后的行数。
     *
     * @param line      文本行
     * @param baseFont 中文字体
     * @return 至少 1 行
     */
    private static int countWrappedLines(String line, BaseFont baseFont) {
        float textWidthPt = baseFont.getWidthPoint(line, NAME_FONT_SIZE_PT);
        return Math.max(1, (int) Math.ceil(textWidthPt / LABEL_WIDTH_PT));
    }

    /**
     * 渲染单张标签：条码图片 → 条码号 → 名称文本行，整体居中。
     *
     * @param document     PDF 文档
     * @param row          标签行
     * @param image        预渲染的条码图片（渲染失败时为 null，标签退化为纯文字）
     * @param barcodeFont 条码号字体
     * @param nameFont    名称行字体
     */
    private static void writeLabel(Document document, BarcodeLabelRow row, Image image, Font barcodeFont, Font nameFont)
            throws Exception {
        Paragraph content = new Paragraph();
        content.setAlignment(Element.ALIGN_CENTER);
        content.setLeading(LABEL_LEADING_PT);

        // 条码图片：已按码制渲染并等比缩放到标签宽度内
        if (image != null) {
            content.add(new Chunk(image, 0f, 0f, false));
            content.add(Chunk.NEWLINE);
        }

        // 条码号
        if (StringUtils.isNotBlank(row.getBarcodeContent())) {
            Paragraph barcodeText = new Paragraph(row.getBarcodeContent(), barcodeFont);
            barcodeText.setAlignment(Element.ALIGN_CENTER);
            barcodeText.setSpacingAfter(2f);
            content.add(barcodeText);
        }
        document.add(content);

        // 名称文本行：从上到下依次渲染，空行跳过
        Paragraph nameContent = new Paragraph();
        nameContent.setAlignment(Element.ALIGN_CENTER);
        nameContent.setLeading(LABEL_LEADING_PT);
        if (row.getNameLines() != null) {
            for (String line : row.getNameLines()) {
                if (StringUtils.isBlank(line)) {
                    continue;
                }
                Paragraph nameLine = new Paragraph(line, nameFont);
                nameLine.setAlignment(Element.ALIGN_CENTER);
                nameContent.add(nameLine);
            }
        }
        document.add(nameContent);
    }

    /**
     * 按码制渲染条码 PNG 并转为 iText 图片，等比缩放到标签宽度内。
     * 渲染失败仅告警并返回 null，标签退化为纯文字，不中断整批打印。
     */
    private static Image createBarcodeImage(String content, BarcodeFormat format) {
        if (StringUtils.isBlank(content) || format == null) {
            return null;
        }
        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 2);
            BitMatrix bitMatrix = new MultiFormatWriter().encode(content, format,
                    BARCODE_IMAGE_WIDTH_PX, BARCODE_IMAGE_HEIGHT_PX, hints);
            BufferedImage bufferedImage = MatrixToImageWriter.toBufferedImage(bitMatrix);
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(bufferedImage, "PNG", outputStream);
            Image image = Image.getInstance(outputStream.toByteArray());
            image.scaleToFit(LABEL_WIDTH_PT, BARCODE_IMAGE_MAX_HEIGHT_PT);
            image.setAlignment(Element.ALIGN_CENTER);
            return image;
        } catch (Exception e) {
            log.warn("生成条码图片失败: format={}, error={}", format, e.getMessage());
            return null;
        }
    }

    /**
     * 加载 PDF 中文字体：优先工作目录宋体，其次类路径 MSYH.TTC（复制临时文件后加载），最后回退内置字体。
     */
    static BaseFont createChineseBaseFont() {
        // 优先工作目录下的 simsun.ttc（Windows 部署环境）
        try {
            return BaseFont.createFont(WINDOWS_FONTS_SIMSUN_TTC_0, BaseFont.IDENTITY_H, BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            log.warn("工作目录宋体加载失败，尝试类路径字体: {}", e.getMessage());
        }
        // 类路径中文字体：TTC 无法流式读取，先复制到临时文件
        try (InputStream fontStream = BarcodeLabelPdfUtil.class.getResourceAsStream(CLASSPATH_FONT_PATH)) {
            if (fontStream != null) {
                File tempFont = File.createTempFile("font", ".ttc");
                tempFont.deleteOnExit();
                try (FileOutputStream fos = new FileOutputStream(tempFont)) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = fontStream.read(buffer)) != -1) {
                        fos.write(buffer, 0, bytesRead);
                    }
                }
                return BaseFont.createFont(tempFont.getAbsolutePath(), BaseFont.IDENTITY_H, BaseFont.NOT_EMBEDDED);
            }
        } catch (Exception e) {
            log.warn("类路径中文字体加载失败: {}", e.getMessage());
        }
        // 兜底内置字体（不支持中文），避免字体缺失导致整次下载失败
        log.warn("未找到中文字体文件，PDF 中文可能无法正常显示");
        try {
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            throw new ServiceException(CommonErrorCode.EXPORT_ERROR, "PDF字体初始化失败");
        }
    }

    /**
     * 标签间灰色虚线分隔线。
     */
    private static LineSeparator buildDottedLine() {
        LineSeparator dottedLine = new LineSeparator();
        dottedLine.setLineColor(BaseColor.GRAY);
        dottedLine.setLineWidth(0.5f);
        dottedLine.setPercentage(100f);
        return dottedLine;
    }
}
