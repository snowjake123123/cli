package com.huake.erp.business.util;

public class JhStringUtil {

    /**
     * 获得以.分割的字符串最后一部分，如果没有.则返回源字符串
     *
     * @param input 字符串
     * @return 处理后的字符串
     */
    public static String getLastPartAfterDot(String input) {
        // 使用lastIndexOf(".")找到最后一个"."的位置
        int lastIndexOfDot = input.lastIndexOf(".");

        // 如果找到了"."，则从该位置之后截取字符串；如果没有找到，则返回原字符串
        if (lastIndexOfDot != -1) {
            return input.substring(lastIndexOfDot + 1);
        } else {
            return input;  // 没有"."的情况
        }
    }

}
