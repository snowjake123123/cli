package com.huake.erp.common.tools.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.text.CharPool;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.system.SystemUtil;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import io.netty.util.CharsetUtil;
import lombok.extern.slf4j.Slf4j;

import javax.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * 文件名格式化工具类
 *
 * @author 杨海生
 * @since 2025-01-17
 */
@Slf4j
public class FileNameFormatUtil {
    private static final String ILLEGAL_CHARS = "\\/:*?\"<>|！#￥%……（）+";
    private static final int MAX_FILE_NAME_LENGTH = 255;

    /**
     * 格式化文件名
     *
     * @param originalFilename 原始文件名
     * @return 格式化后的文件名
     */
    public static String formatFileName(String originalFilename) {
        originalFilename = FileStorageNameUtil.cleanName(originalFilename);
        // 获取文件后缀名
        String suffix = FileUtil.getSuffix(originalFilename);
        // 获取文件名长度
        int fileNameLength = CharSequenceUtil.byteLength(originalFilename, CharsetUtil.UTF_8);
        // 去除文件名中的空格
//        originalFilename = originalFilename.replace(" ", "");
        // 清除文件名中的在Windows下不支持的非法字符
        originalFilename = FileNameUtil.cleanInvalid(originalFilename);
        // 如果文件名长度超过默认文件名长度
        if (fileNameLength > FileConstant.DEFAULT_FILE_NAME_LENGTH) {
            log.debug("文件名过长！文件名 = {}, 文件名长度 == {}", originalFilename, fileNameLength);
            // 去除文件名中的后缀名
            originalFilename = originalFilename.replace(CharPool.DOT + suffix, "");
            // 保留默认文件名长度，并添加后缀名
            originalFilename = subFileNameByte(FileConstant.DEFAULT_FILE_NAME_LENGTH, originalFilename) + CharPool.DOT + suffix;
        }
        return FileStorageNameUtil.cleanName(originalFilename);
    }


    /**
     * 文件预览office-app-view 文件名兼容
     *
     * @param fileName 文件名
     * @return
     */
    public static String format4OfficeAppView(String fileName) {
        // 移除非法字符
        for (char c : ILLEGAL_CHARS.toCharArray()) {
            fileName = fileName.replace(String.valueOf(c), "");
        }

        // 截断过长的文件名
        if (fileName.length() > MAX_FILE_NAME_LENGTH) {
            fileName = fileName.substring(0, MAX_FILE_NAME_LENGTH);
        }
        String name = FileNameUtil.getName(fileName);
        if (CharSequenceUtil.equals(CharSequenceUtil.strip(name, StrPool.DOT), FileNameUtil.getSuffix(fileName))) {
            log.error("format4OfficeAppView fileName is empty");
            fileName = "Unknown-name-file" + name;
        }
        return fileName;
    }

    private static String subFileNameByte(int n, String fileName) {
        byte[] bytes = fileName.getBytes(CharsetUtil.UTF_8);
        byte[] truncatedBytes = Arrays.copyOfRange(bytes, 0, n);
        String truncatedstring = new String(truncatedBytes);
        if (truncatedstring.contains("�")) {
            n--;
            return subFileNameByte(n, fileName);
        }
        return truncatedstring;
    }

    private static String cleanFileName(String fileName) {
        boolean isWindows = SystemUtil.getOsInfo().isWindows();
        if (isWindows) {
            // Windows 不允许 : * ? " < > | 这些符号
            return fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
        } else {
            // Linux/Mac 可以保留冒号，只清理其他非法字符
            return fileName.replaceAll("[\\\\*?\"<>|]", "_");
        }
    }


    public static String buildContentDisposition(String fileName, HttpServletRequest request) {
        fileName = URLEncoder.encode(cleanFileName(fileName), StandardCharsets.UTF_8).replace("\\+", "%20");
        String userAgent = request.getHeader("User-Agent");

        // IE、Edge 旧版（Trident 内核）
        if (userAgent != null && (userAgent.contains("MSIE") || userAgent.contains("Trident"))) {
            try {
                // IE 只认 ISO8859-1
                String isoFileName = new String(fileName.getBytes(StandardCharsets.UTF_8), "ISO8859-1");
                return "attachment; filename=\"" + isoFileName + "\"";
            } catch (Exception e) {
                return "attachment; filename=\"" + fileName + "\"";
            }
        }

        // 其他浏览器（Chrome、Firefox、Safari、Edge 新版）
        return "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''" + fileName;
    }

}
