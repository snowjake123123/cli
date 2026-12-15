package com.huake.erp.business.service.printutils.getpos;

import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Image;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfGState;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfStamper;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;


public class TestUtils {

    public static void main(String[] args) throws IOException, DocumentException {
        // 原文件
        File file = new File("D:\\1\\1.pdf");
        // 处理后的文件
        FileOutputStream outputStream = new
                FileOutputStream("D:\\1\\1a.pdf");
        // 读
        PdfReader reader = new PdfReader(new FileInputStream(file));
        PdfStamper stamper = new PdfStamper(reader, outputStream);
        // 获取关键词坐标
        float[] xyz = PdfUtils.getKeyWords(reader, "印章");
        if (xyz != null) {
            System.out.println("has1");
            System.out.println("x：" + xyz[0]);
            System.out.println("y：" + xyz[1]);
            System.out.println("页码：" + xyz[2]);
            // 将印章图片放在pdf文件的第？页
            PdfContentByte over = stamper.getOverContent((int) xyz[2]);
            // 需要插入的图片
            Image contractSealImg = Image.getInstance("D:\\1\\2.png");
            // 保存状态
            over.saveState();
            // 图片处理
            PdfGState pdfGState = new PdfGState();
            // 给图片设置透明度，一般不需要
            pdfGState.setFillOpacity(0.8F);
            over.setGState(pdfGState);
            // 设置图片位置
            contractSealImg.setAbsolutePosition(xyz[0], xyz[1] - 50);
            // 设置图片大小
//            contractSealImg.scaleAbsolute(100, 100);
            // 将图片添加到pdf文件
            over.addImage(contractSealImg);
            over.restoreState();
        }

        // 获取关键词坐标
        float[] xyz1 = PdfUtils.getKeyWords(reader, "logo");
        if (xyz1 != null) {
            System.out.println("has2");
            System.out.println("x：" + xyz1[0]);
            System.out.println("y：" + xyz1[1]);
            System.out.println("页码：" + xyz1[2]);
            // 将印章图片放在pdf文件的第？页
            PdfContentByte over1 = stamper.getOverContent((int) xyz1[2]);
            // 需要插入的图片
            Image contractSealImg1 = Image.getInstance("D:\\1\\3.png");
            // 保存状态
            over1.saveState();
            // 图片处理
            PdfGState pdfGState1 = new PdfGState();
            // 给图片设置透明度，一般不需要
            pdfGState1.setFillOpacity(0.8F);
            over1.setGState(pdfGState1);
            // 设置图片位置
            contractSealImg1.setAbsolutePosition(xyz1[0] - 40, xyz1[1] - 25);
            // 设置图片大小
//        contractSealImg1.scaleAbsolute(100, 100);
            // 将图片添加到pdf文件
            over1.addImage(contractSealImg1);
            over1.restoreState();

        }
        stamper.setFormFlattening(true);
        // 关闭流
        stamper.close();
        reader.close();
        outputStream.close();
    }
}