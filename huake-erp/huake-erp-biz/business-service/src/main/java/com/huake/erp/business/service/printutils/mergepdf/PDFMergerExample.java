package com.huake.erp.business.service.printutils.mergepdf;

import org.apache.pdfbox.multipdf.PDFMergerUtility;

import java.io.FileNotFoundException;

public class PDFMergerExample {
    public static void main(String[] args) throws FileNotFoundException {
        // 定义要合并的PDF文件路径
        String[] filesToMerge = {"D:\\1\\1.pdf", "D:\\1\\1a.pdf", "D:\\1\\1b.pdf", "D:\\1\\1c.pdf", "D:\\1\\1d.pdf"};

        // 创建PDF合并工具实例
        PDFMergerUtility merger = new PDFMergerUtility();

        // 遍历要合并的PDF文件列表
        for (String file : filesToMerge) {
            merger.addSource(file); // 将每个文件添加到合并工具
        }

        // 设置合并后的目标文件
        merger.setDestinationFileName("D:\\1\\merged.pdf");

//        try {
//            // 执行合并操作
//            merger.mergeDocuments();
//            System.out.println("PDF合并完成！");
//        } catch (IOException e) {
//            System.err.println("PDF合并失败：" + e.getMessage());
//        }
    }
}