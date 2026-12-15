package com.huake.erp.business.excel.handler;

import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.util.BooleanUtils;
import com.alibaba.excel.write.handler.CellWriteHandler;
import com.alibaba.excel.write.handler.SheetWriteHandler;
import com.alibaba.excel.write.handler.context.CellWriteHandlerContext;
import com.alibaba.excel.write.handler.context.SheetWriteHandlerContext;
import com.alibaba.excel.write.metadata.holder.WriteSheetHolder;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.metadata.style.WriteFont;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Picture;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFFont;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Slf4j
public class MergeAndImageFillHandler implements CellWriteHandler, SheetWriteHandler {


    /**
     * 需要合并的行数
     */
    private static final int MERGE_ROW_COUNT = 45;
    /**
     * 数据处理开始列
     */
    private static final int COLUMN_INDEX = 0;
    /**
     * 需要插入的附件图片
     */
    private final BufferedImage image;
    /**
     * 当前页面
     */
    private final Integer currentPage;

    /**
     * 总页数
     */
    private final Integer totalPage;
    /**
     * 是否第一行
     */
    private boolean isFirstRow = true;


    private final String productNos;

    private final String orderNo;

    public MergeAndImageFillHandler(BufferedImage image, String productNos, String orderNo, Integer currentPage, Integer totalPage) {
        this.image = image;
        this.productNos = productNos;
        this.orderNo = orderNo;
        this.currentPage = currentPage;
        this.totalPage = totalPage;
    }


    @Override
    public void afterSheetCreate(SheetWriteHandlerContext context) {
        Sheet sheet = context.getWriteSheetHolder().getSheet();
        sheet.setFitToPage(Boolean.TRUE);
        // 设置A4纸张大小
        sheet.getPrintSetup().setPaperSize(PrintSetup.A4_PAPERSIZE);
        //设置输出居中
        sheet.setHorizontallyCenter(true);

        //添加页脚
        //创建或获取Font对象
        Font font = new XSSFFont();
        font.setFontHeightInPoints((short) 10); // 设置字体大小
        font.setFontName("宋体"); // 设置字体名称

        WriteFont writeFont = new WriteFont();
        context.getWriteWorkbookHolder().createFont(writeFont, font, true);

        //添加页头
//        if (StringUtils.isNotEmpty(productNos) && StringUtils.isNotEmpty(orderNo)) {
//            Header header = sheet.getHeader();
//            header.setCenter("订单编号:" + orderNo);
//        }


//        HeaderFooter footer = sheet.getFooter();
//        footer.setCenter(currentPage + "/" + totalPage);

    }

    @Override
    public void afterCellDispose(CellWriteHandlerContext context) {
        Boolean isHead = context.getHead();

        if (BooleanUtils.isNotTrue(context.getHead())) {
            // 第一个单元格
            // 只要不是头 一定会有数据 当然fill的情况 可能要context.getCellDataList() ,这个需要看模板，因为一个单元格会有多个 WriteCellData
            WriteCellData<?> cellData = context.getFirstCellData();
            WriteCellStyle writeCellStyle = cellData.getOrCreateStyle();
            writeCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
            writeCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        }

        if (isFirstRow && !isHead) {
            isFirstRow = false;
            this.handleImageAndMergeCells(context, image);


        }
    }

    /**
     * 处理合并单元格
     *
     * @param context 写入上下文
     * @param image   图片信息
     */
    private void handleImageAndMergeCells(CellWriteHandlerContext context, BufferedImage image) {
        // 合并单元格
        this.mergeCells(context); // 假设从第二列开始合并

        // 图片宽高比判断并旋转
//        if ((double) image.getWidth() / image.getHeight() > 1) {
//            image = this.processImage(image);
//        }

        // 写入并设置图片
        try {
            this.writeAndCenterImage(context, image);
        } catch (IOException e) {
            log.error("Failed to write image into Excel");
        }
    }

    /**
     * 合并单元格
     *
     * @param context 写入上下文
     */
    private void mergeCells(CellWriteHandlerContext context) {
        WriteSheetHolder writeSheetHolder = context.getWriteSheetHolder();
        Sheet sheet = writeSheetHolder.getSheet();
        int rowIndex = context.getRowIndex() + 1;
        sheet.addMergedRegion(new CellRangeAddress(rowIndex, rowIndex + MERGE_ROW_COUNT, COLUMN_INDEX, COLUMN_INDEX));
    }

    /**
     * 旋转图片90度
     *
     * @param img 图片date
     * @return 处理后的图片io
     */
    private BufferedImage processImage(BufferedImage img) {
        double ratio = (double) img.getWidth() / img.getHeight();
        if (ratio > 1) {
            //内存中创建新图片（老图片旋转90度之后），其宽、高与原始图片相反
            BufferedImage rotateImg = new BufferedImage(img.getHeight(), img.getWidth(), img.getType());
            //新建变换（变换的实际效果和代码顺序是反的，下面实际效果是先旋转后平移）
            AffineTransform trans = new AffineTransform();
            //2.由于原点在左上角，所以顺时针旋转90度后图片在可视范围左侧，需向右移动过来
            trans.translate(img.getHeight(), 0);
            //1.原始图片顺时针旋转90度，若想任意角度，请自行修改
            trans.rotate(Math.PI * 0.5);

            //获取新建内存图片的“图形对象”，通过它在内存图片中绘图
            Graphics2D graphics2D = (Graphics2D) rotateImg.getGraphics();
            //绘图前，先设置变换对象，应用上面的旋转、平移
            graphics2D.setTransform(trans);

            //将老图片，从新图片的原点（0,0）点开始绘制到新图片中
            graphics2D.drawImage(img, 0, 0, null);
            // 释放Graphics2D资源
            graphics2D.dispose();
            // 返回旋转后的图片
            return rotateImg;
        } else {
            return img; // 如果宽高比不大于1，则不处理
        }
    }

    /**
     * 向sheet中插入图片
     *
     * @param context 文本输入上下文
     * @param image   图片信息
     */
    private void writeAndCenterImage(CellWriteHandlerContext context, BufferedImage image) throws IOException {
        Workbook workbook = context.getWriteWorkbookHolder().getWorkbook();
        Sheet sheet = context.getWriteSheetHolder().getSheet();
        Drawing<?> patriarch = sheet.createDrawingPatriarch();
        ClientAnchor anchor = workbook.getCreationHelper().createClientAnchor();

        int picWidth = image.getWidth();
        int picHeight = image.getHeight();
        double a4WidthPixels = 210 * 65 / 25.4; // 300 DPI 计算的宽度
        double scaleFactor = 1;
        // 如果图片宽度超过A4宽度，则按比例缩放
        if (picWidth > a4WidthPixels) {
            scaleFactor = a4WidthPixels / picWidth;
            picWidth = (int) (picWidth * scaleFactor);
            picHeight = (int) (picHeight * scaleFactor);
        }

        int colWidth = sheet.getColumnWidth(context.getColumnIndex()) / 256; // 转换为像素
        int rowHeight = (int) Math.ceil((double) sheet.getDefaultRowHeightInPoints() / 72.0 * 96 * MERGE_ROW_COUNT); // 转换为像素
//        double scaleFactor = Math.max((double) colWidth / picWidth, (double) rowHeight / picHeight);

//        picWidth = (int) (picWidth * scaleFactor);
//        picHeight = (int) (picHeight * scaleFactor);

        // 计算居中位置
        int colStart = context.getColumnIndex();
        int rowStart = context.getRowIndex() + 1;
        anchor.setCol1(colStart);
        anchor.setRow1(rowStart);
        anchor.setDx1((short) (colWidth / 2 - picWidth / 2));
        anchor.setDy1((short) (rowHeight / 2 - picHeight / 2));
        anchor.setCol2(colStart);
        anchor.setRow2(rowStart + MERGE_ROW_COUNT);
        anchor.setDx2((short) (colWidth / 2 - picWidth / 2 + picWidth));
        anchor.setDy2((short) (rowHeight / 2 - picHeight / 2 + picHeight));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        byte[] bytes = baos.toByteArray();
        int pictureIndex = workbook.addPicture(bytes, Workbook.PICTURE_TYPE_PNG);
        Picture picture = patriarch.createPicture(anchor, pictureIndex);
        // 调整图片大小
        picture.resize(scaleFactor);
    }

}
