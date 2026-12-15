package com.huake.erp.user.util;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.CharsetUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import lombok.extern.slf4j.Slf4j;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Date;
import java.util.List;

/**
 * 导入/导出 excel 公共代码处理
 *
 * @author heyangyang
 * @since 2023-12-14
 */
@Slf4j
public class ExcelUtil {
    /**
     * 设置响应头
     *
     * @param response
     */
    public static void setMetaDataAndFileName(HttpServletResponse response, String fileName) throws UnsupportedEncodingException {
        // 重要! 设置返回格式是excel形式
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        // 设置编码格式
        response.setCharacterEncoding(CharsetUtil.UTF_8);
        // 设置响应头
        String fileDate = DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN);
        response.setHeader("Content-disposition", "attachment;filename=" + URLEncoder.encode(fileName + fileDate, "UTF-8"));
        response.setHeader("Pragma", "No-cache");
    }

    /**
     * 设置响应头
     *
     * @param response
     */
    public static void setMetaData(HttpServletResponse response) {
        // 重要! 设置返回格式是excel形式
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        // 设置编码格式
        response.setCharacterEncoding(CharsetUtil.UTF_8);
        // 设置响应头
        String fileDate = DateUtil.format(new Date(), DatePattern.PURE_DATETIME_PATTERN);
        response.setHeader("Content-disposition", "attachment;filename=" + fileDate + "exportOrderData.xlsx");
        response.setHeader("Pragma", "No-cache");
    }

    /**
     * 单数据导出
     *
     * @param excelWriter 写入excel
     * @param index       sheet页
     * @param baseList    需要写入的数据
     * @return
     */
    public static void writeSheet(ExcelWriter excelWriter, int index, int rowIndex, List<?> baseList) {
        // 写入模板文件的第一个sheet 索引0
        WriteSheet writeSheet = EasyExcelFactory.writerSheet(index)
                .relativeHeadRowIndex(rowIndex)
                .build();
        excelWriter.write(baseList, writeSheet);
    }

    /**
     * 单数据导出
     *
     * @param excelWriter 写入excel
     * @param index       sheet页
     * @param baseList    需要写入的数据
     * @return
     */
    public static void writeColumn(ExcelWriter excelWriter, int index, int rowIndex, int columnIndex, List<?> baseList) {
        // 写入模板文件的第一个sheet 索引0
        WriteSheet writeSheet = EasyExcelFactory.writerSheet(index)
                .relativeHeadRowIndex(rowIndex)
                .build();
        excelWriter.write(baseList, writeSheet);
    }

    /**
     * 关闭excel
     *
     * @param excelWriter 写入excel
     * @param response    响应
     */
    public static void close(ExcelWriter excelWriter, HttpServletResponse response) throws IOException {
        if (excelWriter != null) {
            // 3.3.1 必须调用 finish 完成写入
            excelWriter.finish();
        }
        // 关闭响应流（3.3.1 需确保流刷新+关闭）
        try {
            if (response.getOutputStream() != null) {
                response.getOutputStream().flush();
                response.getOutputStream().close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
