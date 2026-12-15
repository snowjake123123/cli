package com.huake.erp.system.util;

import cn.hutool.core.collection.CollUtil;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 请求参数处理
 *
 * @author heyangyang
 * @since 2025-09-09
 */


public class RequestNullCommonUtil {

    /**
     * 将"空"字符串转换成""
     *
     * @param list    字符串集合
     * @param nullStr
     * @return 转换后的字符串集合
     */
    public static List<String> convertNullValue(List<String> list, String nullStr) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        return list.stream().map(str -> nullStr.equals(str) ? StringUtils.EMPTY : str).collect(Collectors.toList());
    }

}
