package com.huake.erp.business.service.printutils.mergepdf;

import cn.hutool.core.collection.CollUtil;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.RectangleReadOnly;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfImportedPage;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfWriter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

public class MergePdfPageLine {

    public static void main(String[] args) throws DocumentException, IOException {
        File file1 = new File("D:\\1\\1.pdf");
        File file2 = new File("D:\\1\\2.pdf");
        File file3 = new File("D:\\1\\3.pdf");
        File file4 = new File("D:\\1\\1a.pdf");
        File file5 = new File("D:\\1\\2a.pdf");
        File file6 = new File("D:\\1\\3a.pdf");
        File file7 = new File("D:\\1\\1b.pdf");
        List<File> files = CollUtil.toList(file1, file2, file3, file4, file5, file6, file7);
        mergePdfPage(files, "D:\\1\\1all.pdf");
    }

    /**
     * 合并PDF页
     *
     * @param files    待合并的零散PDF文件
     * @param filePath 合并后的结果文件路径
     * @throws IOException       PDF文件操作异常
     * @throws DocumentException PdfWriter实例时异常
     */
    public static void mergePdfPage(List<File> files, String filePath) throws IOException, DocumentException {
        int dymic = 3;
        final float spacing = 50f;
        Document doc = new Document();
        PdfWriter writer = null;
        PdfContentByte cb = null;
        float offsetY = 0f;
        for (int i = 1; i <= files.size(); i++) {
            File file = files.get(i - 1);
            PdfReader reader = new PdfReader(file.getAbsolutePath());
            if (i == 1) {
                Rectangle pageSize = reader.getPageSize(1);
                if (pageSize.getHeight() > 280f) {
                    dymic = 3;
                }
                doc.setPageSize(new RectangleReadOnly(pageSize.getWidth(), pageSize.getHeight() * dymic + spacing));
                doc.setMargins(0, 0, 0, 0);
                File newFile = new File(filePath);
                if (newFile.exists()) {
                    newFile.delete();
                }
                writer = PdfWriter.getInstance(doc, Files.newOutputStream(newFile.toPath()));
                doc.open();
                cb = writer.getDirectContent();
            }
            //只取读取文档的第一页（若要读取所有页，这里加循环每页,且i的迭代逻辑要改下，当前业务先取第一页）
            PdfImportedPage page = writer.getImportedPage(reader, 1); // page #1
            float documentWidth = doc.getPageSize().getWidth();
            float documentHeight = doc.getPageSize().getHeight();

            float pageWidth = page.getWidth();
            float pageHeight = page.getHeight();

            //是否每页第dymic个文件
            float four = i % dymic;
            float scale = 1;
            float offsetX = (documentWidth - (pageWidth * scale));
            if (four == 1) {
                doc.newPage();
                offsetY = pageHeight * (dymic - 1) + spacing;
            }

            cb.addTemplate(page, scale, 0, 0, scale, offsetX, offsetY);
            offsetY -= pageHeight;
        }
        doc.close();
    }

    /**
     * 合并PDF页
     *
     * @param files    待合并的零散PDF文件
     * @param filePath 合并后的结果文件路径
     * @throws IOException       PDF文件操作异常
     * @throws DocumentException PdfWriter实例时异常
     */
    public static void mergePdfPageTwo(List<File> files, String filePath) throws IOException, DocumentException {
        int dymic = 2;
        final float spacing = 20f;
        Document doc = new Document();
        PdfWriter writer = null;
        PdfContentByte cb = null;
        float offsetY = 0f;
        for (int i = 1; i <= files.size(); i++) {
            File file = files.get(i - 1);
            PdfReader reader = new PdfReader(file.getAbsolutePath());
            if (i == 1) {
                Rectangle pageSize = reader.getPageSize(1);
                if (pageSize.getHeight() > 280f) {
                    dymic = 2;
                }
                doc.setPageSize(new RectangleReadOnly(pageSize.getWidth(), pageSize.getHeight() * dymic + spacing));
                doc.setMargins(0, 0, 20, 0);
                File newFile = new File(filePath);
                if (newFile.exists()) {
                    newFile.delete();
                }
                writer = PdfWriter.getInstance(doc, Files.newOutputStream(newFile.toPath()));
                doc.open();
                cb = writer.getDirectContent();
            }
            //只取读取文档的第一页（若要读取所有页，这里加循环每页,且i的迭代逻辑要改下，当前业务先取第一页）
            PdfImportedPage page = writer.getImportedPage(reader, 1); // page #1
            float documentWidth = doc.getPageSize().getWidth();

            float pageWidth = page.getWidth();
            float pageHeight = 319.5f;

            //是否每页第dymic个文件
            float four = i % dymic;
            float scale = 1;
            float offsetX = (documentWidth - (pageWidth * scale));
            if (four == 1) {
                doc.newPage();
                offsetY = pageHeight * (dymic - 1) + spacing;
            }

            cb.addTemplate(page, scale, 0, 0, scale, offsetX, offsetY);
            offsetY -= pageHeight;
        }
        doc.close();
    }

    /**
     * 合并PDF页
     *
     * @param files    待合并的零散PDF文件
     * @param filePath 合并后的结果文件路径
     * @throws IOException       PDF文件操作异常
     * @throws DocumentException PdfWriter实例时异常
     */
    public static void mergeAttachmentPdfPage(List<File> files, String filePath) throws IOException, DocumentException {
        int dymic = 1;
        final float spacing = 50f;
        Document doc = new Document();
        PdfWriter writer = null;
        PdfContentByte cb = null;
        float offsetY = 0f;
        for (int i = 1; i <= files.size(); i++) {
            File file = files.get(i - 1);
            PdfReader reader = new PdfReader(file.getAbsolutePath());
            if (i == 1) {
                Rectangle pageSize = reader.getPageSize(1);
                if (pageSize.getHeight() > 280f) {
                    dymic = 1;
                }
                doc.setPageSize(reader.getPageSize(1));
                doc.setMargins(0, 0, 0, 0);
                File newFile = new File(filePath);
                if (newFile.exists()) {
                    newFile.delete();
                }
                writer = PdfWriter.getInstance(doc, Files.newOutputStream(newFile.toPath()));
                doc.open();
                cb = writer.getDirectContent();
            }
            //只取读取文档的第一页（若要读取所有页，这里加循环每页,且i的迭代逻辑要改下，当前业务先取第一页）
            PdfImportedPage page = writer.getImportedPage(reader, 1); // page #1
            float documentWidth = doc.getPageSize().getWidth();
            float documentHeight = doc.getPageSize().getHeight();

            float pageWidth = page.getWidth();
            float pageHeight = page.getHeight();

            //是否每页第dymic个文件
            float four = i % dymic;
            float scale = 1;
            float offsetX = (documentWidth - (pageWidth * scale));
            if (four == 1) {
                doc.newPage();
                offsetY = pageHeight * (dymic - 1) + spacing;
            }

            cb.addTemplate(page, scale, 0, 0, scale, offsetX, offsetY);
            offsetY -= pageHeight;
        }
        doc.close();
    }
}
