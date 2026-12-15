package com.huake.erp.common.tools.util;

import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.text.CharSequenceUtil;
import io.netty.util.CharsetUtil;
import org.apache.commons.lang3.StringUtils;

import java.net.URLEncoder;

/**
 * 访问url400 url路径处理
 *
 * @author heyangyang
 * @since 2024-03-23
 */
public class FileUrlHandleUtil {

    /**
     * 处理url
     *
     * @param fileUrl 请求访问的url
     * @return 处理后的url
     */
    public static String handlerUrl(String fileUrl) {
        if (StringUtils.isBlank(fileUrl)) {
            return fileUrl;
        }

        String fileNamePart = FileNameUtil.getName(fileUrl);
        String prefixPart = CharSequenceUtil.strip(fileUrl, fileNamePart);
        fileNamePart = URLEncoder.encode(fileNamePart, CharsetUtil.UTF_8).replaceAll("\\+", "%20");
        return prefixPart.concat(fileNamePart);
    }

}
