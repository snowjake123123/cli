package com.huake.erp.business.service.print;

import cn.hutool.core.util.StrUtil;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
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
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import com.itextpdf.text.pdf.draw.LineSeparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 标签打印渲染器（zxing 条码 + iText 标签排版），与具体业务域无关。
 * <p>
 * 调用方负责三件事：字段清单与取值、每页放几张标签、条码内容；本类只认
 * {@link LabelPrintView} 里的标题/副标题/条码图/标签内容四样，且<b>不做任何截断</b>，
 * 长度规则由调用方在装配时定。
 *
 * @author heyangyang
 * @since 2026-10-19
 */
@Slf4j
@Service
public class LabelPrintRenderService {

    /**
     * 条码：一维码
     */
    public static final Integer BARCODE_TYPE_BAR = 1;

    /**
     * 条码：二维码
     */
    public static final Integer BARCODE_TYPE_QR = 2;

    /**
     * 标签版心宽度（cm），产品与资产标签纸同规格
     */
    private static final float LABEL_WIDTH_CM = 5f;

    /**
     * 标签版心边距（pt）
     */
    private static final float LABEL_MARGIN = 10f;

    /**
     * 兜底中文字体（随包发布，系统字体缺失时使用）
     */
    private static final String FALLBACK_FONT_PATH = "/fonts/MSYH.TTC";

    /**
     * 生成条码图片（Base64），失败只记日志返回 null，让标签退化成无条码样式
     *
     * @param content     条码内容
     * @param barcodeType 1 一维码、2 二维码，其余返回 null
     * @return data:image/png;base64 串
     */
    public String generateBarcodeImage(String content, Integer barcodeType) {
        try {
            if (BARCODE_TYPE_QR.equals(barcodeType)) {
                return generateQRCode(content);
            } else if (BARCODE_TYPE_BAR.equals(barcodeType)) {
                return generateBarcode(content);
            }
        } catch (Exception e) {
            log.error("生成条码图片失败", e);
        }
        return null;
    }

    /**
     * 生成二维码图片（Base64）
     */
    String generateQRCode(String content) throws Exception {
        int width = 200;
        int height = 200;
        Map<EncodeHintType, Object> hints = new HashMap<EncodeHintType, Object>();
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 1);

        BitMatrix bitMatrix = new MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, width, height, hints);
        BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);

        return bufferedImageToBase64(image);
    }

    /**
     * 生成条形码图片（Base64）
     */
    String generateBarcode(String content) throws Exception {
        int width = 800;
        int height = 100;
        Map<EncodeHintType, Object> hints = new HashMap<EncodeHintType, Object>();
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 5);

        BitMatrix bitMatrix = new MultiFormatWriter().encode(content, BarcodeFormat.CODE_128, width, height, hints);
        BufferedImage image = MatrixToImageWriter.toBufferedImage(bitMatrix);

        return bufferedImageToBase64(image);
    }

    /**
     * BufferedImage 转 Base64
     */
    String bufferedImageToBase64(BufferedImage image) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ImageIO.write(image, "PNG", outputStream);
        byte[] imageBytes = outputStream.toByteArray();
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
    }

    /**
     * 按模板样式把标签渲染成 PDF 写入输出流。
     *
     * @param labels        标签数据（顺序即打印顺序）
     * @param templateType  模板样式 1–6，null 按样式 1
     * @param labelsPerPage 每页标签数，由调用方按字段数量与宽度决定
     * @param out           输出流，HTTP 场景传 response.getOutputStream()
     */
    public void render(List<LabelPrintView> labels, Integer templateType, int labelsPerPage, OutputStream out) {
        int style = templateType == null ? 1 : templateType;
        try {
            // 使用自定义页面大小，宽度5cm+边距
            float labelWidth = LABEL_WIDTH_CM * 28.35f; // 5cm 转换为点 (1cm = 28.35pt)
            Document document = new Document(new Rectangle(labelWidth + LABEL_MARGIN * 2, PageSize.A4.getHeight()),
                    LABEL_MARGIN, LABEL_MARGIN, LABEL_MARGIN, LABEL_MARGIN);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            // 字体大小
            Font titleFont = new Font(resolveChineseFont(), 12f, Font.BOLD);
            Font contentFont = new Font(titleFont.getBaseFont(), 10f, Font.NORMAL);

            // 创建虚线分割线
            LineSeparator dottedLine = new LineSeparator();
            dottedLine.setLineColor(BaseColor.GRAY);
            dottedLine.setLineWidth(0.5f);
            dottedLine.setPercentage(100f);

            boolean isFirst = true;
            int labelCount = 0;
            for (LabelPrintView label : labels) {
                // 根据每页标签数进行分页，第一页不需要分页
                if (labelCount > 0 && labelCount % labelsPerPage == 0) {
                    document.newPage();
                    isFirst = true;
                }
                labelCount++;

                // 如果不是第一个标签，添加虚线分隔
                if (!isFirst) {
                    document.add(Chunk.NEWLINE);
                    document.add(dottedLine);
                    document.add(Chunk.NEWLINE);
                }
                isFirst = false;

                switch (style) {
                    case 2 -> createLabelStyle2(document, label, titleFont, contentFont);
                    case 3 -> createLabelStyle3(document, label, titleFont, contentFont);
                    case 4 -> createLabelStyle4(document, label, titleFont, contentFont);
                    case 5 -> createLabelStyle5(document, label, titleFont, contentFont);
                    case 6 -> createLabelStyle6(document, label, titleFont, contentFont);
                    default -> createLabelStyle1(document, label, titleFont, contentFont);
                }
            }

            document.close();
            writer.close();
        } catch (Exception e) {
            log.error("生成标签PDF失败", e);
            throw new ServiceException(CommonErrorCode.EXPORT_ERROR, "生成标签PDF失败");
        }
    }

    /**
     * 中文字体三级回退：系统字体 → 类路径字体文件 → 默认字体（可能不支持中文）
     */
    BaseFont resolveChineseFont() throws Exception {
        try {
            // 尝试使用系统字体（Windows 环境）
            return BaseFont.createFont(BizExcelPrintService.WINDOWS_FONTS_SIMSUN_TTC_0, BaseFont.IDENTITY_H, BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            // 如果系统字体不存在，尝试使用类路径中的字体文件
            InputStream fontStream = getClass().getResourceAsStream(FALLBACK_FONT_PATH);
            if (fontStream != null) {
                // 将字体文件复制到临时目录
                java.io.File tempFont = java.io.File.createTempFile("font", ".ttc");
                tempFont.deleteOnExit();
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(tempFont)) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = fontStream.read(buffer)) != -1) {
                        fos.write(buffer, 0, bytesRead);
                    }
                }
                return BaseFont.createFont(tempFont.getAbsolutePath(), BaseFont.IDENTITY_H, BaseFont.NOT_EMBEDDED);
            }
            // 如果都没有，使用默认字体（可能不支持中文）
            log.warn("未找到中文字体文件，使用默认字体");
            return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        }
    }

    /**
     * 样式1：二维码在上，名称+副标题，标签内容在下
     * 二维码 → 名称/副标题 → 分隔线 → 标签内容
     */
    void createLabelStyle1(Document document, LabelPrintView data, Font titleFont, Font contentFont) throws Exception {
        Paragraph content = new Paragraph();
        content.setAlignment(Element.ALIGN_CENTER);
        content.setLeading(12f);

        // 条码图片
        addBarcodeImageLeft(content, data.getBarcodeImage(), 5f, -30f);

        // 名称（右移排版）
        addTitleRight(content, data.getTitle(), titleFont, data.getSubtitle());

        // 粗黑横线分隔
        addSolidLine(content);

        document.add(content);

        // 标签内容（使用表格布局）
        addLabelData(document, data.getLabelData(), contentFont);
    }

    /**
     * 样式2：名称在上，二维码在下
     * 名称/副标题 → 分隔线 → 标签内容 → 二维码
     */
    void createLabelStyle2(Document document, LabelPrintView data, Font titleFont, Font contentFont) throws Exception {
        Paragraph content = new Paragraph();
        content.setAlignment(Element.ALIGN_CENTER);
        content.setLeading(12f);

        // 名称（带副标题）
        addTitle(content, data.getTitle(), titleFont, true, data.getSubtitle());

        // 粗黑横线分隔
        addSolidLine(content);

        document.add(content);

        // 标签内容（使用表格布局）
        addLabelData(document, data.getLabelData(), contentFont);

        // 添加空行
        Paragraph emptyContent = new Paragraph();
        emptyContent.add(Chunk.NEWLINE);
        emptyContent.add(Chunk.NEWLINE);
        emptyContent.add(Chunk.NEWLINE);
        emptyContent.add(Chunk.NEWLINE);
        emptyContent.add(Chunk.NEWLINE);
        document.add(emptyContent);

        // 条码图片
        Paragraph barcodeContent = new Paragraph();
        addBarcodeImage(barcodeContent, data.getBarcodeImage(), 40f, 60, 60, Element.ALIGN_CENTER);
        document.add(barcodeContent);
    }

    /**
     * 样式3：名称在上，条码在上
     */
    void createLabelStyle3(Document document, LabelPrintView data, Font titleFont, Font contentFont) throws Exception {
        Paragraph content = new Paragraph();
        content.setAlignment(Element.ALIGN_CENTER);
        content.setLeading(12f); // 行高
        // 名称
        if (StrUtil.isNotBlank(data.getTitle())) {
            Paragraph title = new Paragraph(data.getTitle(), titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(2f); // 与副标题保持间距
            content.add(title);

            if (StrUtil.isNotBlank(data.getSubtitle())) {
                // 副标题比标题小两号
                Font subtitleFont = new Font(contentFont.getBaseFont(), 8f, Font.NORMAL, BaseColor.GRAY);
                Paragraph subtitle = new Paragraph(data.getSubtitle(), subtitleFont);
                subtitle.setAlignment(Element.ALIGN_CENTER);
                subtitle.setSpacingAfter(5f); // 与下方图片保持间距
                content.add(subtitle);
            }
            content.add(Chunk.NEWLINE);
        }
        // 条码图片
        if (StrUtil.isNotBlank(data.getBarcodeImage())) {
            try {
                String base64Data = data.getBarcodeImage().replace("data:image/png;base64,", "");
                byte[] imageBytes = Base64.getDecoder().decode(base64Data);
                Image image = Image.getInstance(imageBytes);
                // 限制图片宽度
                image.scaleToFit(120, 30);
                image.setAlignment(Element.ALIGN_CENTER);
                // 使用 Chunk 添加图片，设置垂直偏移避免遮挡
                Chunk imageChunk = new Chunk(image, 10f, 0, false);
                content.add(imageChunk);
                // 图片后添加换行，与下方内容保持间距
                content.add(Chunk.NEWLINE);
            } catch (Exception e) {
                log.warn("添加条码图片失败: {}", e.getMessage());
            }
        }
        // 添加粗黑横线分隔条码和下方内容
        LineSeparator solidLine = new LineSeparator();
        solidLine.setLineColor(BaseColor.BLACK);
        solidLine.setLineWidth(1.5f);
        solidLine.setPercentage(90f);
        content.add(solidLine);
        content.add(Chunk.NEWLINE);
        document.add(content);

        // 标签内容（使用表格布局）
        addLabelData(document, data.getLabelData(), contentFont);
    }

    /**
     * 样式4：条码在下
     */
    void createLabelStyle4(Document document, LabelPrintView data, Font titleFont, Font contentFont) throws Exception {
        // 标签内容（使用表格布局）
        addLabelData(document, data.getLabelData(), contentFont);

        Paragraph content = new Paragraph();
        content.setAlignment(Element.ALIGN_CENTER);
        content.setLeading(12f);
        content.add(Chunk.NEWLINE);
        content.add(Chunk.NEWLINE);
        // 条码图片
        addBarcodeImage(content, data.getBarcodeImage(), 10f, 120, 30, Element.ALIGN_CENTER);

        document.add(content);
    }

    /**
     * 样式5：无条码，仅标签
     */
    void createLabelStyle5(Document document, LabelPrintView data, Font titleFont, Font contentFont) throws Exception {
        // 标签内容（使用表格布局）
        addLabelData(document, data.getLabelData(), contentFont);
    }

    /**
     * 样式6：无条码，只有名称和标签内容
     */
    void createLabelStyle6(Document document, LabelPrintView data, Font titleFont, Font contentFont) throws Exception {
        Paragraph content = new Paragraph();
        content.setAlignment(Element.ALIGN_CENTER);
        content.setLeading(12f);

        // 名称
        addTitle(content, data.getTitle(), titleFont, false, data.getSubtitle());

        document.add(content);

        // 标签内容（使用表格布局）
        addLabelData(document, data.getLabelData(), contentFont);
    }

    /**
     * 名称 + 副标题（左移排版，配样式1 的条码在左上）
     */
    void addTitleRight(Paragraph content, String title, Font titleFont, String subtitle) {
        if (StrUtil.isNotBlank(title)) {
            Paragraph titleParagraph = new Paragraph(title, titleFont);
            titleParagraph.setAlignment(Element.ALIGN_CENTER);
            titleParagraph.setSpacingAfter(2f);
            titleParagraph.setIndentationLeft(30f);
            content.add(titleParagraph);

            // 副标题
            if (StrUtil.isNotBlank(subtitle)) {
                Font subtitleFont = new Font(titleFont.getBaseFont(), 8f, Font.NORMAL, BaseColor.GRAY);
                Paragraph subtitleParagraph = new Paragraph(subtitle, subtitleFont);
                subtitleParagraph.setAlignment(Element.ALIGN_CENTER);
                subtitleParagraph.setSpacingAfter(5f);
                subtitleParagraph.setIndentationLeft(20f);
                content.add(subtitleParagraph);
            }
        }
    }

    /**
     * 添加名称（可带副标题）
     */
    void addTitle(Paragraph content, String title, Font titleFont, boolean subTitle, String subtitle) {
        if (StrUtil.isNotBlank(title)) {
            Paragraph titleParagraph = new Paragraph(title, titleFont);
            titleParagraph.setAlignment(Element.ALIGN_CENTER);
            titleParagraph.setSpacingAfter(2f);
            content.add(titleParagraph);
            if (subTitle && StrUtil.isNotBlank(subtitle)) {
                Font subtitleFont = new Font(titleFont.getBaseFont(), 8f, Font.NORMAL, BaseColor.GRAY);
                Paragraph subtitleParagraph = new Paragraph(subtitle, subtitleFont);
                subtitleParagraph.setAlignment(Element.ALIGN_CENTER);
                subtitleParagraph.setSpacingAfter(5f);
                content.add(subtitleParagraph);
            }
        }
    }

    void addBarcodeImageLeft(Paragraph content, String barcodeImage, float offsetX, float offsetY) {
        content.setAlignment(Element.ALIGN_LEFT);
        if (StrUtil.isNotBlank(barcodeImage)) {
            try {
                String base64Data = barcodeImage.replace("data:image/png;base64,", "");
                byte[] imageBytes = Base64.getDecoder().decode(base64Data);
                Image image = Image.getInstance(imageBytes);
                image.scaleToFit(25, 25);
                image.setAlignment(Element.ALIGN_LEFT);
                Chunk imageChunk = new Chunk(image, offsetX, offsetY, false);
                content.add(imageChunk);
            } catch (Exception e) {
                log.warn("添加条码图片失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 添加条码图片
     */
    void addBarcodeImage(Paragraph content, String barcodeImage, float offsetX, float fitWidth, float fitHeight, int alignment) {
        if (StrUtil.isNotBlank(barcodeImage)) {
            try {
                String base64Data = barcodeImage.replace("data:image/png;base64,", "");
                byte[] imageBytes = Base64.getDecoder().decode(base64Data);
                Image image = Image.getInstance(imageBytes);
                image.scaleToFit(fitWidth, fitHeight);
                image.setAlignment(alignment);
                Chunk imageChunk = new Chunk(image, offsetX, 0, false);
                content.add(imageChunk);
                content.add(Chunk.NEWLINE);
            } catch (Exception e) {
                log.warn("添加条码图片失败: {}", e.getMessage());
            }
        }
    }

    /**
     * 添加粗黑横线
     */
    void addSolidLine(Paragraph content) {
        LineSeparator solidLine = new LineSeparator();
        solidLine.setLineColor(BaseColor.BLACK);
        solidLine.setLineWidth(1.5f);
        solidLine.setPercentage(90f);
        content.add(solidLine);
        content.add(Chunk.NEWLINE);
    }

    /**
     * 添加标签内容
     * 使用表格布局确保 key 和 value 对齐，即使内容过长换行也不会错位
     */
    void addLabelData(Document document, Map<String, String> labelData, Font contentFont) throws Exception {
        if (labelData == null || labelData.isEmpty()) {
            return;
        }

        // 创建表格，2列：key列和value列
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100f);
        // 设置列宽比例：key占45%，value占55%
        table.setWidths(new float[]{0.45f, 0.55f});
        // 移除表格边框
        table.getDefaultCell().setBorder(Rectangle.NO_BORDER);
        // 设置单元格内边距
        table.getDefaultCell().setPadding(0f);
        table.getDefaultCell().setPaddingBottom(4f);

        Font keyFont = new Font(contentFont.getBaseFont(), contentFont.getSize(), Font.NORMAL, BaseColor.GRAY);
        Font valueFont = new Font(contentFont.getBaseFont(), contentFont.getSize(), Font.NORMAL, BaseColor.BLACK);

        for (Map.Entry<String, String> entry : labelData.entrySet()) {
            String value = entry.getValue();
            String key = entry.getKey();

            // 如果 key 为 null，跳过
            if (key == null) {
                continue;
            }

            // 如果 value 为 null，设为空字符串
            if (value == null) {
                value = "";
            }

            // 添加 key 单元格（左对齐）
            PdfPCell keyCell = new PdfPCell(new Paragraph(key, keyFont));
            keyCell.setBorder(Rectangle.NO_BORDER);
            keyCell.setHorizontalAlignment(Element.ALIGN_LEFT);
            keyCell.setVerticalAlignment(Element.ALIGN_TOP);
            keyCell.setPaddingRight(0f);
            table.addCell(keyCell);

            // 添加 value 单元格（左对齐）
            PdfPCell valueCell = new PdfPCell(new Paragraph(value, valueFont));
            valueCell.setBorder(Rectangle.NO_BORDER);
            valueCell.setHorizontalAlignment(Element.ALIGN_LEFT);
            valueCell.setVerticalAlignment(Element.ALIGN_TOP);
            table.addCell(valueCell);
        }

        document.add(table);
    }
}
