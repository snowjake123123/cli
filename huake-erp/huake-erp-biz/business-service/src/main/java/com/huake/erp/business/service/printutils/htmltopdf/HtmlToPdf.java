package com.huake.erp.business.service.printutils.htmltopdf;


import com.aspose.html.License;

public class HtmlToPdf {
    public static void main(String[] args) throws Exception {
        License license = new License();
        license.setLicense("D:\\Aspose.License.xml");
        // 输入的HTML文件路径
        String inputHtmlPath = "D:\\1\\1.html";
        // 输出的PDF文件路径
        String outputPdfPath = "D:\\1\\1.pdf";

        // Source HTML document
        com.aspose.html.HTMLDocument htmlDocument = new com.aspose.html.HTMLDocument(inputHtmlPath);
        // Initialize PdfSaveOptions
        com.aspose.html.saving.PdfSaveOptions options = new com.aspose.html.saving.PdfSaveOptions();
        options.setJpegQuality(100);
        // Output file path
        String outputPDF = outputPdfPath;
        // Convert HTML to PDF
        com.aspose.html.converters.Converter.convertHTML(htmlDocument, options, outputPDF);
    }
}