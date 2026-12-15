package com.huake.erp.business.service.printutils;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Excel 打印-单元格图片插入工具（表头 LOGO 等）
 * <p>
 * 图片按「原始宽高比」缩放绘制：目标尺寸取原图 80% 并不超过单元格所在合并区，
 * 锚点终点按像素级偏移(dx2/dy2)精确推算，避免 POI 将图片拉伸填满整数单元格边界导致变形
 * （旧实现固定按 4 列宽×N 行高设锚点，窄高合并区(如差旅单 A1:C3)中横版 LOGO 会被拉变形）。
 *
 * @author sunxk
 * @since 2026-10-22
 */
@Slf4j
public final class ExcelImageInsertUtil {

    /**
     * 1 像素 ≈ 9525 EMU
     */
    private static final int EMU_PER_PIXEL = 9525;

    /**
     * 图片缩放比例（相对原图）
     */
    private static final double IMAGE_SCALE = 0.8;

    private ExcelImageInsertUtil() {
    }

    /**
     * 在指定单元格插入网络图片（支持 3xx 重定向），保持原始宽高比
     *
     * @param workbook 工作簿
     * @param sheet    工作表
     * @param cell     锚点单元格（取合并区左上角单元格）
     * @param imageUrl 图片 URL
     * @throws IOException 下载失败时抛出
     */
    public static void insertImageToCell(Workbook workbook, Sheet sheet, Cell cell, String imageUrl) throws IOException {
        HttpURLConnection connection = openConnection(imageUrl);
        try (InputStream imageIs = connection.getInputStream()) {
            byte[] imageBytes = IOUtils.toByteArray(imageIs);
            int format = getImageFormat(imageUrl);
            int pictureIdx = workbook.addPicture(imageBytes, format);
            Drawing<?> drawing = sheet.createDrawingPatriarch();
            ClientAnchor anchor = buildRatioAnchor(sheet, cell, imageBytes);
            if (anchor == null) {
                return;
            }
            drawing.createPicture(anchor, pictureIdx);
        } finally {
            connection.disconnect();
        }
    }

    /**
     * 按图片原始宽高比构建锚点：目标=原图80%且不超过合并区，锚点终点按像素级偏移精确推算
     *
     * @param sheet      工作表
     * @param cell       锚点单元格
     * @param imageBytes 图片字节
     * @return 锚点；图片无法解析时返回 null
     */
    private static ClientAnchor buildRatioAnchor(Sheet sheet, Cell cell, byte[] imageBytes) {
        BufferedImage img;
        try {
            img = ImageIO.read(new ByteArrayInputStream(imageBytes));
        } catch (IOException e) {
            log.error("[print-image] 图片解析失败", e);
            return null;
        }
        if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0) {
            return null;
        }
        int col1 = cell.getColumnIndex();
        int row1 = cell.getRowIndex();
        // 可用区域：单元格所在合并区（无合并则取单元格自身）的像素宽高
        CellRangeAddress region = findMergedRegion(sheet, col1, row1);
        int availW = region != null
                ? sumColumnPixels(sheet, region.getFirstColumn(), region.getLastColumn())
                : columnPixels(sheet, col1);
        int availH = region != null
                ? sumRowPixels(sheet, region.getFirstRow(), region.getLastRow())
                : rowPixels(sheet, row1);
        // 目标尺寸：原图 80% 缩放，保持宽高比，不超过可用区域
        double ratio = (double) img.getWidth() / img.getHeight();
        int targetW = (int) Math.round(img.getWidth() * IMAGE_SCALE);
        int targetH = (int) Math.round(img.getHeight() * IMAGE_SCALE);
        if (availW > 0 && targetW > availW) {
            targetW = availW;
            targetH = (int) Math.round(targetW / ratio);
        }
        if (availH > 0 && targetH > availH) {
            targetH = availH;
            targetW = (int) Math.round(targetH * ratio);
        }
        targetW = Math.max(1, targetW);
        targetH = Math.max(1, targetH);
        // 锚点终点(col2,row2,dx2,dy2)按目标尺寸逐列/行推进推算，dx2/dy2 为末列/末行内的像素偏移，
        // 使图片严格按 targetW×targetH 绘制（保持原比例），不被整数单元格边界拉伸
        int col2 = col1;
        int row2 = row1;
        int coveredW = 0;
        int coveredH = 0;
        while (col2 < 500 && coveredW + columnPixels(sheet, col2) < targetW) {
            coveredW += columnPixels(sheet, col2);
            col2++;
        }
        while (row2 < 5000 && coveredH + rowPixels(sheet, row2) < targetH) {
            coveredH += rowPixels(sheet, row2);
            row2++;
        }
        ClientAnchor anchor = sheet.getWorkbook().getCreationHelper().createClientAnchor();
        anchor.setCol1(col1);
        anchor.setRow1(row1);
        anchor.setCol2(col2);
        anchor.setRow2(row2);
        anchor.setDx1(0);
        anchor.setDy1(0);
        anchor.setDx2((targetW - coveredW) * EMU_PER_PIXEL);
        anchor.setDy2((targetH - coveredH) * EMU_PER_PIXEL);
        return anchor;
    }

    private static HttpURLConnection openConnection(String imageUrl) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(imageUrl).openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(10000);
        int status = connection.getResponseCode();
        if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP
                || status == HttpURLConnection.HTTP_SEE_OTHER) {
            String newUrl = connection.getHeaderField("Location");
            connection.disconnect();
            connection = (HttpURLConnection) new URL(newUrl).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
        }
        return connection;
    }

    private static CellRangeAddress findMergedRegion(Sheet sheet, int col, int row) {
        for (CellRangeAddress region : sheet.getMergedRegions()) {
            if (region.isInRange(row, col)) {
                return region;
            }
        }
        return null;
    }

    private static int columnPixels(Sheet sheet, int col) {
        return Math.max(1, (int) sheet.getColumnWidthInPixels(col));
    }

    private static int sumColumnPixels(Sheet sheet, int from, int to) {
        int sum = 0;
        for (int c = from; c <= to; c++) {
            sum += columnPixels(sheet, c);
        }
        return sum;
    }

    private static int rowPixels(Sheet sheet, int row) {
        Row r = sheet.getRow(row);
        if (r == null) {
            return 20;
        }
        // 1pt = 1/72 inch, 按 96dpi 折算像素
        return Math.max(1, (int) Math.round(r.getHeightInPoints() * 1.333));
    }

    private static int sumRowPixels(Sheet sheet, int from, int to) {
        int sum = 0;
        for (int r = from; r <= to; r++) {
            sum += rowPixels(sheet, r);
        }
        return sum;
    }

    /**
     * 根据 URL 后缀获取图片格式
     */
    private static int getImageFormat(String imageUrl) {
        String lowerUrl = imageUrl.toLowerCase();
        if (lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg")) {
            return Workbook.PICTURE_TYPE_JPEG;
        } else {
            // 默认按 PNG 处理
            return Workbook.PICTURE_TYPE_PNG;
        }
    }
}
