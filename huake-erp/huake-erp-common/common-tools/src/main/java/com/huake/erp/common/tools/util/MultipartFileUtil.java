package com.huake.erp.common.tools.util;

import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.text.CharSequenceUtil;
import io.netty.util.CharsetUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLEncoder;

/**
 * @author xiaokang
 * @since 2023-02-13
 */
@Slf4j
public final class MultipartFileUtil {


    /**
     * 读取网络中的图片
     *
     * @param fileUrl 网络资源地址
     * @return #{@link File}
     */
    public static File urlToFile(String filePath, String fileUrl) {
        File tempFile = new File(filePath);
        try {
            FileUtils.copyURLToFile(formatURL(fileUrl), tempFile);
            return tempFile;
        } catch (IOException e) {
            log.error("urlToFile exception fileUrl = {} filePath = {}", fileUrl, filePath, e);
        }
        return null;
    }


    public static URL formatURL(String fileUrl) throws MalformedURLException {
        return new URL(formatUrlPath(fileUrl));
    }

    public static String formatUrlPath(String fileUrl) {
        String fileNamePart = FileNameUtil.getName(fileUrl);
        String prefixPart = CharSequenceUtil.strip(fileUrl, fileNamePart);
        // 替换文件名称中的空格
        fileNamePart = URLEncoder.encode(fileNamePart, CharsetUtil.UTF_8).replace("+", "%20");
        return prefixPart + fileNamePart;
    }


    private MultipartFileUtil() {
    }
}
