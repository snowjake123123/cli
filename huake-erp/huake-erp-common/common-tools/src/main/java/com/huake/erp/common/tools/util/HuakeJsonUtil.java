package com.huake.erp.common.tools.util;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

import java.util.Map;

/**
 * @author wangkai
 * @since 2023-07-17
 */
public final class HuakeJsonUtil {

    private HuakeJsonUtil() {
    }

    /**
     * 将JSON的long,转成String,以防止精度丢失
     *
     * @return String
     */
    public static String toJsonStr(Object obj) {
        JSONObject jsonObject = JSONUtil.parseObj(obj);
        long2String(jsonObject);
        return jsonObject.toString();
    }

    /**
     * 将JSON的long,转成String,以防止精度丢失
     */
    public static void long2String(JSONObject jsonObject) {
        for (Map.Entry<String, Object> entry : jsonObject.entrySet()) {
            if (entry.getValue() instanceof JSONObject) {
                long2String(jsonObject.getJSONObject(entry.getKey()));
            }
            if (entry.getValue() instanceof JSONArray jsonArray) {
                for (int i = 0; i < jsonArray.size(); i++) {
                    long2String(jsonArray.getJSONObject(i));
                }
            }
            if (entry.getValue() instanceof Long val) {
                jsonObject.set(entry.getKey(), String.valueOf(val));
            }

        }
    }
}
