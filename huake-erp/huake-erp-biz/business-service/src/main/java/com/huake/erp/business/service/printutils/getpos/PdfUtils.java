package com.huake.erp.business.service.printutils.getpos;


import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfReaderContentParser;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * Pdf定位工具类
 */
@Slf4j
public class PdfUtils {

    /**
     * @param filepath 文件路径
     * @param keyWords 关键词
     * @return float[] 坐标
     * @Author lcl
     * @Date 11:24 2023/10/12
     * @Description 用于供外部类调用获取关键字所在PDF文件坐标
     */
    public static float[] getKeyWordsByPath(String filepath, String keyWords) {
        float[] coordinate = null;
        try {
            PdfReader pdfReader = new PdfReader(filepath);
            coordinate = getKeyWords(pdfReader, keyWords);
        } catch (IOException e) {
            log.info("getKeyWordsByPath position exception", e);
        }
        return coordinate;
    }

    /**
     * @param pdfReader 流
     * @param keyWords  关键词
     * @return float[] 坐标
     * @Author lcl
     * @Date 11:26 2023/10/12
     * @Description 获取关键字所在PDF坐标
     */
    public static float[] getKeyWords(PdfReader pdfReader, String keyWords) {
        float[] coordinate = null;
        int page;
        try {
            int pageNum = pdfReader.getNumberOfPages();
            PdfReaderContentParser pdfReaderContentParser = new PdfReaderContentParser(pdfReader);
            CustomRenderListener renderListener = new CustomRenderListener();
            renderListener.setKeyWord(keyWords);
            for (page = 1; page <= pageNum; page++) {
                renderListener.setPage(page);
                pdfReaderContentParser.processContent(page, renderListener);
                coordinate = renderListener.getPcoordinate();
                if (coordinate != null) {
                    break;
                }
            }
        } catch (IOException e) {
            log.info("getKeyWords position exception", e);
        }
        return coordinate;
    }
}
