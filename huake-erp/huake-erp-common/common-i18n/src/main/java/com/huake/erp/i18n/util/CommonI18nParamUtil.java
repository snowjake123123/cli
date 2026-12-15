package com.huake.erp.i18n.util;

import cn.hutool.core.text.StrPool;
import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

/**
 * 参数组装信息
 *
 * @author heyangyang
 * @since 2025-09-30
 */

public class CommonI18nParamUtil {

    /**
     * 获取参数的{}
     *
     * @param param 参数
     * @return 参数的{}
     */
    public static String getCurlyBracesParam(Object param) {
        if (Objects.isNull(param)) {
            return StringUtils.EMPTY;
        }
        return StrPool.DELIM_START + param + StrPool.DELIM_END;
    }

}