package com.huake.erp.user.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.google.common.collect.Maps;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 字典工具类
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public final class DictUtils {

    /**
     * 字典管理 cache key
     */
    private static final String SYS_DICT_KEY = "common:sys_dict:";

    private static final SysDictTypeService TYPE_SERVICE = SpringUtil.getBean("sysDictTypeService");

    private DictUtils() {
    }

    /**
     * 设置字典缓存
     *
     * @param key       参数键
     * @param dictDatas 字典数据列表
     */
    public static void setDictCache(String key, List<SysDictData> dictDatas) {
        RedisUtil.strSet(getCacheKey(key), dictDatas);
    }

    /**
     * 获取字典缓存
     *
     * @param key 参数键
     * @return dictDatas 字典数据列表
     */
    public static List<SysDictData> getDictCache(String key) {
        return RedisUtil.strGet(getCacheKey(key));
    }

    /**
     * 删除指定字典缓存
     *
     * @param key 字典键
     */
    public static void removeDictCache(String key) {
        RedisUtil.delete(key);
    }

    /**
     * 清空字典缓存
     */
    public static void clearDictCache() {
        RedisUtil.delByPattern(SYS_DICT_KEY, RedisUtil.LikeType.AFTER);
    }

    /**
     * 设置cache key
     *
     * @param configKey 参数键
     * @return 缓存键key
     */
    public static String getCacheKey(String configKey) {
        return SYS_DICT_KEY + configKey;
    }

    /**
     * 根据类型获取字典值+字典值名称显示对应的数据 <dictValue, dictLabel>
     *
     * @param dictType 字典类型
     * @return 组合后的数据
     */
    public static Map<String, String> selectDictByType(String dictType) {
        Map<String, String> map = TYPE_SERVICE.selectDictByType(dictType);
        if ((DictDataEnum.CRM_TERMS_OF_PAYMENT.getDictType().equals(dictType))) {
            map.put("3", "自定义");
        }
        return map;
    }

    /**
     * 根据类型获取字典值+字典值名称显示对应的数据 <dictValue, dictLabel>
     *
     * @param dictType 字典类型
     * @param values   字典值幾何
     * @return 组合后的数据
     */
    public static Map<String, String> selectDictByTypeAndValue(String dictType, Collection<String> values) {
        if (CharSequenceUtil.isBlank(dictType) || CollUtil.isEmpty(values)) {
            return Maps.newHashMap();
        }
        List<SysDictData> dictDatas = TYPE_SERVICE.getDictDatas(dictType);
        if (CollUtil.isEmpty(dictDatas)) {
            return Maps.newHashMap();
        }
        dictDatas = dictDatas.stream().filter(d -> values.contains(d.getDictValue())).toList();
        return dictDatas.stream().collect(Collectors.toMap(SysDictData::getDictValue, SysDictData::getDictLabel));
    }

    /**
     * 根据类型、值集合获取字典名称集合 <dictLabel>
     *
     * @param dictType
     * @param valueList
     * @return
     */
    public static List<String> getDictLabelList(String dictType, List<String> valueList) {
        Map<String, String> map = selectDictByType(dictType);
        if (MapUtil.isEmpty(map)) {
            return CollUtil.newArrayList();
        }
        List<String> labelList = CollUtil.newArrayList();
        valueList.forEach(v -> labelList.add(map.get(v)));
        return labelList;
    }

    /**
     * 根据类型、值获取字典名称dictLabel
     *
     * @param dictType
     * @param value
     * @return
     */
    public static String getDictLabel(String dictType, String value) {
        Map<String, String> map = selectDictByType(dictType);
        if (MapUtil.isEmpty(map)) {
            return "";
        }
        return map.get(value);
    }

}
