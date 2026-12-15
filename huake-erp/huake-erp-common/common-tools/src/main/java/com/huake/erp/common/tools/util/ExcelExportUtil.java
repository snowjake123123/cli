package com.huake.erp.common.tools.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.CharsetUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.builder.ExcelWriterBuilder;
import com.alibaba.excel.write.builder.ExcelWriterSheetBuilder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.model.system.vo.req.ExcelExportVo;
import com.huake.erp.model.system.vo.req.ExcelImportErrorVo;
import lombok.extern.slf4j.Slf4j;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Excel导出工具类
 *
 * @author wangkai
 * @since 2023-03-17
 */
@Slf4j
public final class ExcelExportUtil {

    private ExcelExportUtil() {
    }


    /**
     * 导出 默认sheet页
     *
     * @param fileName 导出文件名
     * @param clazz    导出类对象
     * @param dataList 导出数据的集合
     * @param response 响应对象
     * @param <T>      导出数据的泛型
     */
    public static <T> void export(String fileName,
                                  Class<T> clazz,
                                  List<T> dataList,
                                  HttpServletResponse response) {
        export(fileName, null, clazz, dataList, response);
    }


    /**
     * 导出Excel - 无模板
     *
     * @param fileName  导出文件名
     * @param sheetName sheet标签页名
     * @param clazz     导出数据对象Class
     * @param dataList  导出数据的集合
     * @param response  响应对象
     * @param <T>       导出数据泛型
     */
    public static <T> void export(String fileName,
                                  String sheetName,
                                  Class<T> clazz,
                                  List<T> dataList,
                                  HttpServletResponse response) {
        if (Objects.isNull(dataList)) {
            throw new ServiceException(CommonErrorCode.EXPORT_DATA_EMPTY);
        }
        try {
            String stName = setResponseAndReturnSheetName(fileName, sheetName, response);
            EasyExcelFactory.write(response.getOutputStream(), clazz)
                    .sheet(stName)
                    .doWrite(dataList);
        } catch (Exception e) {
            log.error("export data list write exception", e);
            throw new ServiceException(CommonErrorCode.EXPORT_ERROR, e.getMessage());
        }
    }


    /**
     * 导出Excel - 模板导出
     *
     * @param exportVo Excel导出参数
     * @param response 响应对象
     */
    public static <T> void exportWithTemplate(ExcelExportVo<T> exportVo, HttpServletResponse response) {
        if (CollUtil.isEmpty(exportVo.getDataList())) {
            throw new ServiceException(CommonErrorCode.EXPORT_DATA_EMPTY);
        }
        try {
            String stName = setResponseAndReturnSheetName(exportVo.getFileName(), exportVo.getSheetName(), response);

            EasyExcelFactory.write(response.getOutputStream(), exportVo.getClazz())
                    .excelType(ExcelTypeEnum.XLSX)
                    .withTemplate(exportVo.getInputStream())
                    .sheet(stName)
                    .doFill(exportVo.getDataList());
            response.flushBuffer();
        } catch (Exception e) {
            log.error("exportWithTemplate write exception", e);
            throw new ServiceException(CommonErrorCode.EXPORT_TEMPLATE_ERROR, e.getMessage());
        }
    }

    /**
     * 导出提示信息
     *
     * @param errorVo  导出参数
     * @param response 响应对象
     */
    public static void exportComment(ExcelImportErrorVo errorVo, HttpServletResponse response) {
        setResponseAndReturnSheetName(errorVo.getFileName(), null, response);

        try {
            ExcelWriterBuilder writerBuilder = EasyExcelFactory.write(response.getOutputStream())
                    .withTemplate(errorVo.getInputStream())
                    .excelType(ExcelTypeEnum.XLSX)
                    .needHead(false);

            ExcelWriterSheetBuilder writerSheetBuilder = EasyExcelFactory.writerSheet(errorVo.getSheetNo());

            AtomicInteger rowIndex = new AtomicInteger(errorVo.getDataRowIndex());
            for (String comment : errorVo.getCommentList()) {
                writerBuilder.registerWriteHandler(
                        new CommentWriteHandler(
                                errorVo.getHeadRowIndex(),
                                rowIndex.getAndIncrement(),
                                errorVo.getColIndex(),
                                comment,
                                errorVo.getColName()));
            }
            try (ExcelWriter excelWriter = writerBuilder.build()) {
                excelWriter.write(new ArrayList<>(), writerSheetBuilder.build());
            }
        } catch (IOException e) {
            throw new ServiceException(ResultCode.INTERNAL_SERVER_ERROR);
        }
    }


    /**
     * 设置响应头，并且返回文件全名
     *
     * @param fileName  文件名
     * @param sheetName sheet标签名
     * @param response  响应对象
     * @return 文件全名
     */
    private static String setResponseAndReturnSheetName(String fileName,
                                                        String sheetName,
                                                        HttpServletResponse response) {
        // 这里注意 有同学反应使用swagger 会导致各种问题，请直接用浏览器或者用postman
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding(CharsetUtil.UTF_8);
        // 这里URLEncoder.encode可以防止中文乱码
        String fullFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("\\+", "%20");
        fullFileName = fullFileName + ExcelTypeEnum.XLSX.getValue();
        response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fullFileName);
        return CharSequenceUtil.isBlank(sheetName) ? fileName : sheetName;
    }
}
