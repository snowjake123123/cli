package com.huake.erp.business.excel.handler;

import com.alibaba.excel.metadata.Head;
import com.alibaba.excel.metadata.data.ImageData;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.write.handler.CellWriteHandler;
import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.handler.context.CellWriteHandlerContext;
import com.alibaba.excel.write.handler.context.SheetWriteHandlerContext;
import com.alibaba.excel.write.merge.AbstractMergeStrategy;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.holder.WriteTableHolder;
import com.alibaba.excel.write.metadata.style.WriteFont;
import com.huake.erp.common.tools.util.FileDownloadUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFFont;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;

@Slf4j
public class JhExcelHandler extends AbstractMergeStrategy implements SheetWriteHandler, CellWriteHandler {

    /**
     * 当前页面
     */
    private final Integer currentPage;

    /**
     * 总页数
     */
    private final Integer totalPage;

    /**
     * 数据起始行（第一次处理图片时记录）
     */
    private Integer dataStartRow = null;

    public JhExcelHandler(Integer currentPage, Integer totalPage) {
        this.currentPage = currentPage;
        this.totalPage = totalPage;
    }

    /**
     * 判断是否是有效的图片URL
     * 1. 必须是有效的URL协议（http/https/ftp/file等）
     * 2. 必须包含图片扩展名（.jpg, .jpeg, .png, .gif, .bmp, .webp等）
     *
     * @param url 待检查的字符串
     * @return 是否是有效的图片URL
     */
    private boolean isValidImageUrl(String url) {
        if (StringUtils.isBlank(url)) {
            return false;
        }
        String lowerUrl = url.toLowerCase().trim();
        // 必须是有效的URL协议（以xxx://开头）
        if (!lowerUrl.matches("^[a-z][a-z0-9+.-]*://.*")) {
            return false;
        }
        // 必须包含图片扩展名（作为文件扩展名，而不是文本的一部分）
        // 支持常见图片格式：jpg, jpeg, png, gif, bmp, webp, tiff, svg, ico
        return lowerUrl.matches(".*\\.(jpg|jpeg|png|gif|bmp|webp|tiff|svg|ico)(\\?.*)?$");
    }


    //检查当前单元格是否应该与上一行的单元格合并，并在需要时执行合并操作。它还设置了合并区域的边框样式，以确保合并后的单元格看起来与周围的单元格一致
    @Override
    protected void merge(Sheet sheet, Cell cell, Head head, Integer relativeRowIndex) {
        if (relativeRowIndex == null || relativeRowIndex == 0) {
            return;
        }
        int rowIndex = cell.getRowIndex();
        int colIndex = cell.getColumnIndex();
        sheet = cell.getSheet();
        Row preRow = sheet.getRow(rowIndex - 1);
        if (Objects.isNull(preRow)) {
            return;
        }
        //获取上一行的该格
        Cell preCell = preRow.getCell(colIndex);
        if (Objects.isNull(preCell)) {
            return;
        }
        List<CellRangeAddress> list = sheet.getMergedRegions();
        for (CellRangeAddress cellRangeAddress : list) {
            if (cellRangeAddress.containsRow(preCell.getRowIndex()) && cellRangeAddress.containsColumn(preCell.getColumnIndex())) {
                int lastColIndex = cellRangeAddress.getLastColumn();
                int firstColIndex = cellRangeAddress.getFirstColumn();
                CellRangeAddress cra = new CellRangeAddress(rowIndex, rowIndex, firstColIndex, lastColIndex);
                sheet.addMergedRegion(cra);
                // 按模板源合并区域继承边框
                MergedRegionStyleUtil.copyBorderStyle(sheet, cellRangeAddress, cra, preCell);
                return;
            }
        }
    }

    @Override
    public void afterSheetCreate(SheetWriteHandlerContext context) {
        Sheet sheet = context.getWriteSheetHolder().getSheet();
        sheet.setFitToPage(Boolean.TRUE);
        // 设置A4纸张大小
        sheet.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
        sheet.setMargin((short) 3, 0.3);
        sheet.setHorizontallyCenter(true);

        //设置sheet文字大小
        Font font = new XSSFFont();
        font.setFontName("宋体");
        font.setFontHeightInPoints((short) 10); // 设置字体大小，例如8磅

        WriteFont writeFont = new WriteFont();
        context.getWriteWorkbookHolder().createFont(writeFont, font, true);

        //设置页脚
//        HeaderFooter footer = sheet.getFooter();
//        footer.setCenter(currentPage + "/" + totalPage);

        // 移除重复列设置
        sheet.setRepeatingColumns(null);
        // 移除重复行设置
        sheet.setRepeatingRows(null);
    }

    @Override
    public void afterCellDataConverted(WriteSheetHolder writeSheetHolder, WriteTableHolder writeTableHolder, WriteCellData<?> cellData, Cell cell, Head head, Integer rowIndex, Boolean isHead) {

        // 判断是不是图片数据 - 必须是有效的URL且包含图片扩展名
        String cellValue = cellData.getStringValue();
        boolean hasImageValue = ObjectUtils.isNotEmpty(cellData) && StringUtils.isNotBlank(cellValue)
                && isValidImageUrl(cellValue);
        if (hasImageValue) {
            //图片处理 获取OSS图片文件下载设置到ImageData中
            String url = cellData.getStringValue();
//            SysFile sysFile = new SysFile();
//            sysFile.setFilePath(url);
//            sysFile.setFileSourceType(FileConstant.FILE_OSS);
//            sysFile.setFileStoragePath(url.replaceAll(SpringUtil.getProperty("oss.externalNet"), ""));
            try (InputStream fileInputStream = FileDownloadUtils.downloadFile(url)) {
                if (Objects.nonNull(fileInputStream)) {
                    byte[] byteArray = fileInputStream.readAllBytes();
                    ImageData imageData = new ImageData();
                    imageData.setImage(byteArray);

                    cellData.setStringValue(StringUtils.EMPTY);
                    // cell.getRowIndex() 在第一次调用时返回的是数据起始行
                    if (dataStartRow == null) {
                        dataStartRow = cell.getRowIndex();
                    }

                    // 实际行号 = 数据起始行 + 相对索引
//                    int currentRowIndex = (rowIndex != null) ? (dataStartRow + rowIndex) : cell.getRowIndex();
                    setImageValue(imageData, cell, cell.getRowIndex());
                }
            } catch (Exception e) {
                log.warn("{}文件图片无法读取 .选择跳过当前文件，继续下一个附件操作.", url, e);
            }
        }

        //判断是否是文本（排除已处理的图片URL）
        boolean isTextValue = ObjectUtils.isNotEmpty(cellData) && StringUtils.isNotBlank(cellValue)
                && !hasImageValue;
        if (isTextValue) {
            String value = cellData.getStringValue();
            int countNumber = this.countNewLines(value);
            if (countNumber > 23) {
                Font font = new XSSFFont();
                font.setFontHeightInPoints((short) 9);

                CellStyle cellStyle = cell.getCellStyle();
                cellStyle.setFont(font);
                // 应用样式到单元格
                cell.setCellStyle(cellStyle);
            }
        }
    }

    public int countNewLines(String str) {
        if (str == null) {
            return 0;
        }
        // Java中换行符可能为\n, \r, 或者\r\n，这个正则表达式匹配这三种情况
        return str.split("\\r\\n|\\r|\\n", -1).length - 1;
    }

    @Override
    public void afterCellDispose(CellWriteHandlerContext context) {
        this.afterCellDispose(context.getWriteSheetHolder(), context.getWriteTableHolder(), context.getCellDataList(),
                context.getCell(), context.getHeadData(), context.getRelativeRowIndex(), context.getHead());
    }

    @Override
    public void afterCellDispose(WriteSheetHolder writeSheetHolder, WriteTableHolder writeTableHolder,
                                 List<WriteCellData<?>> cellDataList, Cell cell, Head head, Integer relativeRowIndex, Boolean isHead) {

//        Sheet sheet = cell.getSheet();
//        mergeNewRowRightCells(sheet, cell, head, relativeRowIndex);
//        // 设置单元格样式允许换行
//        CellStyle cellStyle = cell.getCellStyle();
//        if (cellStyle == null) {
//            cellStyle = sheet.getWorkbook().createCellStyle();
//        }
//        cellStyle.setWrapText(true);
//        cell.setCellStyle(cellStyle);
//
//        //根据内容调整行高，这里简化处理，未精确计算每个字符串的实际高度
//        Row row = cell.getRow();
//        short defaultHeight = row.getHeight();
//        row.setHeight((short) (defaultHeight * 2));

    }

    /**
     * 添加image图片
     *
     * @param imageData    图片数据
     * @param cell         添加到的列
     * @param currentRowIndex EasyExcel传入的相对行索引
     */
    private void setImageValue(ImageData imageData, Cell cell, int currentRowIndex) throws IOException {
        Sheet sheet = cell.getSheet();
        Workbook workbook = sheet.getWorkbook();

        // 获取合并区域信息
        CellRangeAddress mergedRegion = getMergedRegion(sheet, cell, currentRowIndex);
        int[] dimensions = calculateCellDimensions(sheet, mergedRegion);
        int cellWidth = dimensions[0];  // 总像素宽度
        int cellHeight = dimensions[1]; // 总像素高度

        // 读取图片尺寸
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageData.getImage()));
        int imgWidth = img.getWidth();
        int imgHeight = img.getHeight();
        double imgRatio = (double) imgWidth / imgHeight;

        // 边距设置（单位：像素）
        int margin = 4;
        int availableWidth = cellWidth - 2 * margin;
        int availableHeight = cellHeight - 2 * margin;

        // 计算目标显示尺寸
        int displayWidth, displayHeight;
        int dx = margin; // 水平基础偏移
        int dy = margin; // 垂直基础偏移

        if (imgRatio > (double) availableWidth / availableHeight) {
            // 宽图模式：左右撑满，垂直居中
            displayWidth = availableWidth;
            displayHeight = (int) (displayWidth / imgRatio);
            dy += (availableHeight - displayHeight) / 2; // 垂直居中
        } else {
            // 高图模式：上下撑满，水平居中
            displayHeight = availableHeight;
            displayWidth = (int) (displayHeight * imgRatio);
            dx += (availableWidth - displayWidth) / 2; // 水平居中
        }

        // 创建锚点（关键修改）
        ClientAnchor anchor = workbook.getCreationHelper().createClientAnchor();
        anchor.setAnchorType(ClientAnchor.AnchorType.MOVE_AND_RESIZE);

        // 设置锚点范围（列使用合并区域范围，行从当前单元格开始到合并区域末尾，避免隔行图片向上错位）
        anchor.setCol1(mergedRegion.getFirstColumn());
        anchor.setRow1(mergedRegion.getFirstRow());
        anchor.setCol2(mergedRegion.getLastColumn());
        anchor.setRow2(mergedRegion.getLastRow());

        // 转换像素到EMU（1像素≈9525 EMU）
        anchor.setDx1((int) (dx * 9525));     // 水平偏移
        anchor.setDy1((int) (dy * 9525));     // 垂直偏移
        anchor.setDx2((int) ((dx + displayWidth) * 9525));
        anchor.setDy2((int) ((dy + displayHeight) * 9525));

        // 插入图片
        int picIndex = workbook.addPicture(imageData.getImage(), Workbook.PICTURE_TYPE_PNG);
        sheet.createDrawingPatriarch().createPicture(anchor, picIndex);
    }

    // 辅助方法：获取单元格实际尺寸（像素）
    private int[] calculateCellDimensions(Sheet sheet, CellRangeAddress region) {
        // 列宽计算（精确到像素）
        float totalWidth = 0;
        for (int col = region.getFirstColumn(); col <= region.getLastColumn(); col++) {
            totalWidth += sheet.getColumnWidthInPixels(col);
        }

        // 行高计算（点转像素）
        float totalHeight = 0;
        for (int row = region.getFirstRow(); row <= region.getLastRow(); row++) {
            Row r = sheet.getRow(row);
            float rowHeight = r == null ? sheet.getDefaultRowHeightInPoints() : r.getHeightInPoints();
            totalHeight += rowHeight * 96 / 72; // 1点=1/72英寸，假设96dpi
        }

        return new int[] {(int) totalWidth, (int) totalHeight};
    }

    // 辅助方法：获取合并区域
    private CellRangeAddress getMergedRegion(Sheet sheet, Cell cell, int currentRowIndex) {
        int colIndex = cell.getColumnIndex();

        // 先尝试精确匹配当前行
        for (CellRangeAddress region : sheet.getMergedRegions()) {
            if (region.getFirstRow() <= currentRowIndex && currentRowIndex <= region.getLastRow() &&
                    region.getFirstColumn() <= colIndex && colIndex <= region.getLastColumn()) {
                return region;
            }
        }

        // 没找到时，查找上一行同列的合并区域，复制其列合并模式到当前行
        int prevRowIndex = currentRowIndex - 1;
        for (CellRangeAddress region : sheet.getMergedRegions()) {
            if (region.getFirstRow() <= prevRowIndex && prevRowIndex <= region.getLastRow() &&
                    region.getFirstColumn() <= colIndex && colIndex <= region.getLastColumn()) {
                // 使用上一行的列范围，但应用到当前行
                return new CellRangeAddress(
                        currentRowIndex, currentRowIndex,
                        region.getFirstColumn(), region.getLastColumn()
                );
            }
        }

        // 完全没有匹配，返回单格区域
        return new CellRangeAddress(
                currentRowIndex, currentRowIndex,
                colIndex, colIndex
        );
    }

}
