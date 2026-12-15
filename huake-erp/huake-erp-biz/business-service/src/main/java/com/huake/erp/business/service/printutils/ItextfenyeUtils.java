package com.huake.erp.business.service.printutils;

import com.huake.erp.business.service.print.BizExcelPrintService;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Canvas;
import com.itextpdf.layout.element.Paragraph;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.ResourceUtils;

import java.io.File;
import java.io.IOException;

@Slf4j
public class ItextfenyeUtils {

    public static void pdfs(String pdf, String png, String pdfout) throws IOException {
        log.info("pdfs pdf = {} png = {} pdfOut = {}", pdf, png, pdfout);
        try (PdfReader reader = new PdfReader(pdf);
             PdfWriter writer = new PdfWriter(pdfout);
             PdfDocument pdfDoc = new PdfDocument(reader, writer)) {

            File fontFile = ResourceUtils.getFile(BizExcelPrintService.WINDOWS_FONTS_SIMSUN_TTC_0);
            PdfFont font = PdfFontFactory.createFont(fontFile.getAbsolutePath(), "Identity-H", false);

            int pageCount = pdfDoc.getNumberOfPages();
            for (int i = 1; i <= pageCount; i++) {
                PdfPage page = pdfDoc.getPage(i);
                Canvas canvas = new Canvas(page, pdfDoc.getDefaultPageSize());
                // 添加页码
                String pageNumber = String.format("第 %d 页 / 共 %d 页", i, pageCount);
                float pageWidth = page.getPageSize().getWidth();
                // 页码保持13号字：防重叠由convertToPdf预留的12mm下边距保证，内容底线离页底12mm，
                // 页码文字带约3.5~9mm，两者间隙约3mm
                canvas.setFont(font).setFontSize(13)
                        .showTextAligned(new Paragraph(pageNumber), pageWidth / 2, 10, i, com.itextpdf.layout.property.TextAlignment.CENTER, com.itextpdf.layout.property.VerticalAlignment.BOTTOM, 0);
            }
        } catch (Exception e) {
            log.error("pdfs error:", e);
            throw e;
        }
    }
}
