package com.huake.erp.co.service.report;

import cn.hutool.core.util.IdUtil;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.file.util.MinIoUtil;
import com.huake.erp.file.util.OssUtil;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 工作报告中心-导出文件服务
 * <p>
 * 负责 CSV 内容拼装与导出文件上传（OSS/MinIO），返回可访问的预览链接。
 *
 * @author 苗朝府
 * @since 2026-11-05
 */
@Service
public class CoWrExportService {

    /**
     * 导出文件预览目录
     */
    private static final String EXPORT_PREVIEW_DIR = "export/preview/";

    /**
     * 组装 CSV 文件内容（带 UTF-8 BOM）
     *
     * @param headers 表头
     * @param rows    数据行
     * @return 文件字节
     */
    public byte[] buildCsv(String[] headers, List<String[]> rows) {
        StringBuilder builder = new StringBuilder();
        // BOM 便于 Excel 正确识别 UTF-8
        builder.append('\ufeff');
        builder.append(joinCsvRow(headers)).append("\r\n");
        if (rows != null) {
            for (String[] row : rows) {
                builder.append(joinCsvRow(row)).append("\r\n");
            }
        }
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 上传导出文件到文件存储
     *
     * @param content     文件内容
     * @param fileSuffix  文件后缀（含点）
     * @param contentType 内容类型
     * @return 可访问链接
     */
    public String upload(byte[] content, String fileSuffix, String contentType) {
        String objectPath = EXPORT_PREVIEW_DIR + IdUtil.fastSimpleUUID() + fileSuffix;
        try (InputStream inputStream = new ByteArrayInputStream(content)) {
            if (FileConstant.FILE_MINIO.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
                MinIoUtil.uploadFile(inputStream, FileConfig.MINIO_BUCKET_NAME, objectPath);
                return FileUploadUtils.loadExternalNet() + "/" + objectPath;
            }
            return OssUtil.doUpload(inputStream, objectPath, contentType);
        } catch (Exception ex) {
            throw new ServiceException(ex);
        }
    }

    /**
     * 拼接 CSV 行（转义引号与逗号）
     *
     * @param values 字段值
     * @return CSV 行
     */
    private String joinCsvRow(String[] values) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            String value = values[i] == null ? "" : values[i];
            builder.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        return builder.toString();
    }
}
