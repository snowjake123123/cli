package com.huake.erp.hr.service.attendance;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.events.Event;
import com.itextpdf.kernel.events.IEventHandler;
import com.itextpdf.kernel.events.PdfDocumentEvent;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfPage;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.extgstate.PdfExtGState;
import com.itextpdf.layout.Canvas;
import com.itextpdf.layout.property.TextAlignment;
import com.itextpdf.layout.property.VerticalAlignment;

/**
 * 凭证各页页脚及失效水印，状态取凭证本身。
 *
 * @author sunxk
 * @since 2026-10-18
 */
public class HrAttConfirmPdfPageHandler implements IEventHandler {
    private final PdfFont font;
    private final String certNo;
    private final String generated;
    private final boolean invalid;

    public HrAttConfirmPdfPageHandler(PdfFont font, String certNo, String generated, boolean invalid) {
        this.font = font;
        this.certNo = certNo;
        this.generated = generated;
        this.invalid = invalid;
    }

    /**
     * END_PAGE覆盖所有分页，不能只在首页绘制失效水印。
     */
    @Override
    public void handleEvent(Event event) {
        PdfDocumentEvent documentEvent = (PdfDocumentEvent) event;
        PdfDocument pdf = documentEvent.getDocument();
        PdfPage page = documentEvent.getPage();
        Rectangle size = page.getPageSize();
        PdfCanvas paint = new PdfCanvas(page.newContentStreamAfter(), page.getResources(), pdf);
        if (invalid) {
            paint.saveState().setExtGState(new PdfExtGState().setFillOpacity(0.18f));
            Canvas watermark = new Canvas(paint, pdf, size).setFont(font).setFontSize(64).setFontColor(ColorConstants.RED)
                    .showTextAligned("已失效", size.getWidth() / 2, size.getHeight() / 2,
                            TextAlignment.CENTER, VerticalAlignment.MIDDLE, (float) Math.toRadians(35));
            watermark.close();
            paint.restoreState();
        }
        Canvas footer = new Canvas(paint, pdf, size).setFont(font).setFontSize(7).setFontColor(ColorConstants.DARK_GRAY);
        footer.showTextAligned(certNo + "  生成时间：" + generated, 20 * 72 / 25.4f, 26, TextAlignment.LEFT);
        footer.showTextAligned("第 " + pdf.getPageNumber(page) + " 页", size.getWidth() - 20 * 72 / 25.4f, 26, TextAlignment.RIGHT);
        footer.close();
        paint.release();
    }
}
