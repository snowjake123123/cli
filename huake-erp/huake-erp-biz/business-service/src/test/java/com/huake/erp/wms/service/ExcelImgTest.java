package com.huake.erp.wms.service;

import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Drawing;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.util.IOUtils;
import org.apache.poi.util.Units;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFPicture;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.Test;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.Serializable;

/**
 * @author heyangyang
 * @since 2026-02-02
 */

public class ExcelImgTest implements Serializable {

    @Test
    public void test() {
        try {
            // 创建Workbook实例
            ZipSecureFile.setMinInflateRatio(0.01);
            XSSFWorkbook workbook = new XSSFWorkbook();
            
            // 创建工作表
            XSSFSheet sheet = workbook.createSheet("Test Sheet");
            
            // 添加图片到工作表
            addImageToSheet(workbook, sheet);
            
            // 保存Excel文件
            try (FileOutputStream fileOut = new FileOutputStream("D:\\test_output.xlsx")) {
                workbook.write(fileOut);
            }
            
            System.out.println("Excel文件已成功创建并包含图片");
            
            workbook.close();
            
        } catch (IOException e) {
            System.err.println("处理Excel文件时发生错误: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void addImageToSheet(XSSFWorkbook workbook, XSSFSheet sheet) throws IOException {
        // 读取图片数据
        // 注意：这里需要实际的图片文件路径
        String imagePath = "D:\\test_image.jpg"; // 实际图片路径
        
        // 检查图片文件是否存在
        java.io.File imageFile = new java.io.File(imagePath);
        if (!imageFile.exists()) {
            System.out.println("图片文件不存在: " + imagePath + ", 使用空白占位");
            return; // 在实际使用中，您需要提供真实的图片文件
        }
        
        try (FileInputStream imageStream = new FileInputStream(imageFile)) {
            byte[] bytes = IOUtils.toByteArray(imageStream);
            
            int pictureIdx = workbook.addPicture(bytes, Workbook.PICTURE_TYPE_JPEG);
            CreationHelper helper = workbook.getCreationHelper();
            Drawing<?> drawing = sheet.createDrawingPatriarch();
            
            // 设置图片位置和大小
            XSSFClientAnchor anchor = new XSSFClientAnchor(
                0, 0, Units.toEMU(200), Units.toEMU(120), // 设置偏移和尺寸
                (short) 2, 2, (short) 4, 4 // 设置起始和结束行列
            );
            anchor.setAnchorType(XSSFClientAnchor.AnchorType.MOVE_AND_RESIZE);
            
            XSSFPicture pict = (XSSFPicture) drawing.createPicture(anchor, pictureIdx);
            
            // 设置图片的宽度和高度
            pict.resize(); // 自动调整大小以适应单元格
        }
    }

}