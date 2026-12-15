package com.huake.erp.common.tools.util;

import java.util.Arrays;
import java.util.List;

/**
 * 日期工具类
 * 节假日API地址：<a href="https://timor.tech/api/holiday">...</a>
 *
 * @author xiaokang
 * @since 2025-10-21
 */
public final class DateCommonUtil {

    private DateCommonUtil() {
    }

    public static final List<String> HOLIDAY_URL_LIST =
            Arrays.asList("https://timor.tech/api/holiday/year/{}?type=Y&week=N",
                    "https://date.appworlds.cn/year/{}",
                    "https://api.jiejiariapi.com/v1/holidays/{}");


}
