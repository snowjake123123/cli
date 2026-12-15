package com.huake.erp.business.util;

import org.apache.commons.lang3.StringUtils;

/**
 * html替换标签工具类
 *
 * @author heyangyang
 * @since 2023-10-16
 */
public class HtmlLabelUtil {

    /**
     * 去掉html标签为空字符串
     *
     * @param content 内容
     * @return 去掉标签的html标签
     */
    public static String replaceAllLabel(String content) {
        if (StringUtils.isBlank(content)) {
            return StringUtils.EMPTY;
        }
        return content.replaceAll("<[^>]+>", StringUtils.EMPTY);
    }

}
