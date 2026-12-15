package com.huake.erp.business.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.business.util.converter.JsonConverter;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * JH对JSON处理类
 *
 * @author alan
 * @since 2024-05-21
 */
public class JhJsonUtils {

    /**
     * 规范数字（整数或小数，无前导0、非指数形式），用于识别“数字为文本”的单元格内容
     */
    private static final Pattern NUMERIC_PATTERN = Pattern.compile("-?(0|[1-9]\\d*)(\\.\\d+)?");

    /**
     * 递归查找并收集匹配key的所有层级的键值对。
     *
     * @param json      当前遍历的JSONObject或JSONArray对象
     * @param targetKey 要查找的目标key
     * @param resultMap 存储匹配结果的Map
     * @param prefix    当前层级的前缀，用于构建完整key路径
     */
    private static void searchByKey(JSONObject json, String targetKey, Map<String, Object> resultMap, String prefix) {
        for (Map.Entry<String, Object> entry : json.entrySet()) {
            String currentKey = entry.getKey();
            Object value = entry.getValue();
            String fullKey = currentKey;

            if (currentKey.equals(targetKey)) {
                // 多个层级/多条明细中出现同名列表键(如多段行程各自携带"费用明细"数组)时合并, 避免后段覆盖前段
                Object existing = resultMap.get(fullKey);
                if (existing instanceof JSONArray && value instanceof JSONArray) {
                    ((JSONArray) existing).addAll((JSONArray) value);
                } else {
                    resultMap.put(fullKey, value);
                }
            }

            if (value instanceof JSONObject) {
                searchByKey((JSONObject) value, targetKey, resultMap, fullKey);
            } else if (value instanceof JSONArray array) {
                for (int i = 0; i < array.size(); i++) {
                    Object item = array.get(i);
                    if (item instanceof JSONObject) {
                        searchByKey((JSONObject) item, targetKey, resultMap, fullKey + "[" + i + "]");
                    }
                }
            }
        }
    }

    /**
     * 根据传入的key查询JSONObject所有层级下的匹配项。
     *
     * @param json      原始的JSONObject对象
     * @param targetKey 要查询的key
     * @return 包含匹配项的Map（key为完整路径，value为匹配的值），如果没有找到匹配项则返回null
     */
    public static Map<String, Object> findByKey(JSONObject json, String targetKey) {
        if (json == null || targetKey == null) {
            return null;
        }

        Map<String, Object> resultMap = new HashMap<>();
        searchByKey(json, targetKey, resultMap, "");
        return resultMap.isEmpty() ? null : resultMap;
    }

    /**
     * 查找所有匹配指定key的JSONArray元素，用于处理多层嵌套数组场景。
     * 例如：sourceCardList[].invoiceCards[].invoiceItemDetailList[] 这种三层嵌套数组，
     * 需要将所有层级下的 invoiceItemDetailList 数组元素合并成一个大数组。
     *
     * @param json      原始的JSONObject对象
     * @param targetKey 要查找的目标key
     * @return 所有匹配的JSONArray元素合并后的结果，如果没有找到则返回空数组
     */
    public static JSONArray findAllArrayItemsByKey(JSONObject json, String targetKey) {
        JSONArray result = new JSONArray();
        if (json == null || targetKey == null) {
            return result;
        }
        collectAllArrayItemsByKey(json, targetKey, result);
        return result;
    }

    /**
     * 递归收集所有匹配指定key的JSONArray中的元素。
     */
    private static void collectAllArrayItemsByKey(Object obj, String targetKey, JSONArray result) {
        if (obj instanceof JSONObject jsonObject) {
            for (String key : jsonObject.keySet()) {
                Object value = jsonObject.get(key);
                if (targetKey.equals(key) && value instanceof JSONArray array) {
                    // 找到匹配的数组，将其所有元素添加到结果中
                    result.addAll(array);
                } else {
                    // 继续递归查找
                    collectAllArrayItemsByKey(value, targetKey, result);
                }
            }
        } else if (obj instanceof JSONArray jsonArray) {
            for (Object item : jsonArray) {
                collectAllArrayItemsByKey(item, targetKey, result);
            }
        }
    }

    /**
     * 根据传入的key查询JSONObject所有层级下的匹配项。
     *
     * @param jsonObject 原始的JSONObject对象
     * @param key        要查询的key
     * @return 包含匹配项的Map（key为完整路径，value为匹配的值），如果没有找到匹配项则返回""
     */
    public static String findValueByKey(JSONObject jsonObject, String key) {
        if (jsonObject == null || key == null) {
            return "";
        }

        // 首先检查当前层级是否包含目标key
        if (jsonObject.containsKey(key)) {
            return jsonObject.getString(key);
        }

        // 遍历JSONObject的所有键值对
        for (String innerKey : jsonObject.keySet()) {
            Object value = jsonObject.get(innerKey);

            // 如果值是JSONObject，则递归查找
            if (value instanceof JSONObject) {
                String foundValue = findValueByKey((JSONObject) value, key);
                if (!foundValue.isEmpty()) {
                    return foundValue; // 找到则立即返回
                }
            }
            // 如果值是JSONArray，则遍历数组中的每个元素（假设元素可能是JSONObject）
            if (value instanceof JSONArray jsonArray) {
                for (Object arrayElement : jsonArray) {
                    if (arrayElement instanceof JSONObject) {
                        String foundValue = findValueByKey((JSONObject) arrayElement, key);
                        if (!foundValue.isEmpty()) {
                            return foundValue; // 在数组中找到则立即返回
                        }
                    }
                }
            }
        }
        // 如果遍历完所有层级都没有找到，则返回空字符串
        return "";
    }

    /**
     * 将“数字文本”转换为数值类型，避免导出Excel出现“数字为文本类型”的绿色角标。
     * 仅转换无前导0且位数安全的规范数字（如 3、50、150.25），银行账号等超长数字、订单号/编码等带前导0的文本不会被误转。
     *
     * @param value 原始值
     * @return 规范数字字符串转换为BigDecimal，其他值原样返回
     */
    public static Object convertNumericString(Object value) {
        if (value instanceof String str && NUMERIC_PATTERN.matcher(str).matches() && isExcelSafeNumber(str)) {
            return new BigDecimal(str);
        }
        return value;
    }

    /**
     * 判断数字文本是否适合转成Excel数值单元格。
     * Excel对超过11位的数值会按科学计数法显示（如银行账号 5.71915E+23），国内银行账号一般12~19位，
     * 为避免误转，整数部分超过11位的数字一律保持文本写入。
     *
     * @param str 数字文本（已通过 NUMERIC_PATTERN 校验）
     * @return true：可安全转为数值；false：保持文本
     */
    private static boolean isExcelSafeNumber(String str) {
        String intPart = str;
        if (intPart.startsWith("-")) {
            intPart = intPart.substring(1);
        }
        int dotIndex = intPart.indexOf('.');
        if (dotIndex >= 0) {
            // 只需判断整数部分位数，NUMERIC_PATTERN 已排除前导0
            intPart = intPart.substring(0, dotIndex);
        }
        return intPart.length() <= 11;
    }

    /**
     * 根据replacements 替换originalJsonStr 中的key
     *
     * @param originalJsonStr 需要替换key的jsonStr
     * @param replacements    替换key的map对应mapping
     * @return 被originalJsonStr替换key的JSONObject
     */
    public static JSONObject replaceKeysInJson(String originalJsonStr, Map<String, String> replacements) {
        JSONObject originalJson = JSON.parseObject(originalJsonStr);
        return recursiveReplaceKeys(originalJson, replacements, "");
    }

    /**
     * 将对象转换成json格式的数据
     * Bigdecima 转换为两位小数
     * Date 类型的显示问yyyy-MM-dd
     *
     * @param printData 需要转换的对象
     * @return 显示的数据
     */
    public static String dataProcessingJsonStr(Object printData, Map<String, SysParamSetting> settingMap) {
        if (Objects.isNull(printData)) {
            return StringUtils.EMPTY;
        }
        // 保留位数
        Integer decimalDigit = Integer.valueOf(settingMap.get(SysParamKeyEnum.DECIMAL_DIGIT.getParamKey()).getParamValue());
        // 是否补零
        boolean zeroSwitch = Boolean.parseBoolean(settingMap.get(SysParamKeyEnum.ZERO_SWITCH.getParamKey()).getParamValue());
        ObjectMapper mapper = JsonConverter.getObjectMapper(decimalDigit, zeroSwitch);
        try {
            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(printData);
        } catch (JsonProcessingException e) {
            throw new ServiceException(e);
        }
    }

    /**
     * 递归替换类开始类
     *
     * @param jsonObject   需要替换key的jsonObject
     * @param replacements 替换key的map对应mapping
     * @param currentPath  父级上级key
     * @return 已经替换key
     */
    private static JSONObject recursiveReplaceKeys(JSONObject jsonObject, Map<String, String> replacements, String currentPath) {
        JSONObject newJsonObject = new JSONObject();
        if (Objects.isNull(jsonObject)) {
            return newJsonObject;
        }
        for (String key : jsonObject.keySet()) {
            String fullPath = currentPath.isEmpty() ? key : currentPath + "-" + key;
            Object value = jsonObject.get(key);
            newJsonObject.put(replacements.getOrDefault(fullPath, key), processValue(value, replacements, fullPath));
        }
        return newJsonObject;
    }

    /**
     * 递归替换类执行类
     *
     * @param value        递归JSON的value
     * @param replacements 替换key的map对应mapping
     * @param currentPath  父级上级key
     * @return 处理完毕的json数据
     */
    private static Object processValue(Object value, Map<String, String> replacements, String currentPath) {
        if (value instanceof JSONObject) {
            return recursiveReplaceKeys((JSONObject) value, replacements, currentPath);
        } else if (value instanceof JSONArray) {
            return recursiveReplaceArray((JSONArray) value, replacements, currentPath);
        } else {
            // 数字文本转为数值，避免导出Excel出现“数字为文本类型”的绿色角标
            return convertNumericString(value);
        }
    }

    /**
     * 递归执行jsonArray处理类
     *
     * @param jsonArray    递归JSON的value（jsonArray）类型数据
     * @param replacements 替换key的map对应mapping
     * @param currentPath  父级上级key
     * @return 处理完毕的 JSONArray
     */
    private static JSONArray recursiveReplaceArray(JSONArray jsonArray, Map<String, String> replacements, String currentPath) {
        JSONArray newArray = new JSONArray();
        for (Object o : jsonArray) {
            newArray.add(processValue(o, replacements, currentPath));
        }
        return newArray;
    }
}
