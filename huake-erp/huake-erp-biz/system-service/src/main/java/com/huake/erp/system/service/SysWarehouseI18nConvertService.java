package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.system.dao.SysWarehouseMapper;
import com.huake.erp.user.enums.LangEnum;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * 仓库国际化处理
 *
 * @author heyangyang
 * @since 2025-12-25
 */

@Service
public class SysWarehouseI18nConvertService extends ServiceImpl<SysWarehouseMapper, SysWarehouse> {

    @Resource
    private I18nConverter i18nConverter;

    /**
     * 仓库国际化名称转换
     *
     * @param list              需要转换的数据
     * @param warehouseIdFunc   仓库id字段
     * @param warehouseNameFunc 仓库名称字段
     * @param <T>               数据类型
     */
    public <T> void convertWarehouseI18nName(List<T> list, Function<T, Long> warehouseIdFunc, BiConsumer<T, String> warehouseNameFunc) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        // 如果是本地语言无需转换名称
        Locale locale = UserLocaleContextHolder.getLocale();
//        if (LangEnum.localLanguage(locale.getLanguage())) {
//            return;
//        }

        Set<Long> warehouseIdIds = list.stream()
                .map(warehouseIdFunc)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollUtil.isEmpty(warehouseIdIds)) {
            return;
        }

        Map<Long, SysWarehouse> warehouseIdMap = listByIds(warehouseIdIds).stream()
                .filter(warehouse -> StringUtils.isNotBlank(WarehouseTypeEnum.getBuiltInI18nKeyByType(warehouse.getWarehouseType())))
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, Function.identity()));
        // 无系统内置仓库
        if (CollUtil.isEmpty(warehouseIdMap)) {
            return;
        }

        // 设置国际化名称
        for (T t : list) {
            SysWarehouse warehouse = warehouseIdMap.get(warehouseIdFunc.apply(t));
            if (Objects.isNull(warehouse) || Objects.equals(warehouse.getWarehouseType(), WarehouseTypeEnum.STANDARD.getValue())) {
                continue;
            }
            String warehouseI18nName = getSystemBuiltInWarehouseI18nName(warehouse.getWarehouseType(), locale);
            if (StringUtils.isNotBlank(warehouseI18nName)) {
                warehouseNameFunc.accept(t, warehouseI18nName);
            }
        }
    }

    /**
     * 仓库国际化名称转换 (只处理系统内置的数据)
     *
     * @param warehouseIdList 仓库id列表
     * @return 仓库国际化名称
     */
    public Map<Long, String> convertWarehouseI18nNameById(List<Long> warehouseIdList) {
        Map<Long, String> result = Maps.newHashMap();
        if (CollUtil.isEmpty(warehouseIdList)) {
            return result;
        }
        // 如果是本地语言无需转换名称
        Locale locale = UserLocaleContextHolder.getLocale();
        if (LangEnum.localLanguage(locale.getLanguage())) {
            return result;
        }

        List<SysWarehouse> warehouseList = listByIds(warehouseIdList).stream()
                .filter(warehouse -> StringUtils.isNotBlank(WarehouseTypeEnum.getBuiltInI18nKeyByType(warehouse.getWarehouseType())))
                .toList();
        // 无系统内置仓库
        if (CollUtil.isEmpty(warehouseList)) {
            return result;
        }

        for (SysWarehouse sysWarehouse : warehouseList) {
            String warehouseI18nName = getSystemBuiltInWarehouseI18nName(sysWarehouse.getWarehouseType(), locale);
            if (StringUtils.isNotBlank(warehouseI18nName)) {
                result.put(sysWarehouse.getWarehouseId(), warehouseI18nName);
            }
        }
        return result;
    }

    /**
     * 根据仓库ID列表获取仓库名称映射 (仓库名称 + 内置仓库的国际化数据)
     *
     * @param warehouseIds 仓库ID列表
     * @return 仓库ID与名称的映射关系
     */
    public Map<Long, String> getWarehouseNameMap(List<Long> warehouseIds) {
        if (CollUtil.isEmpty(warehouseIds)) {
            return Collections.emptyMap();
        }
        List<SysWarehouse> sysWarehouses = listByIds(warehouseIds);

        Map<Long, String> warehouseMap = sysWarehouses.stream()
                .collect(Collectors.toMap(SysWarehouse::getWarehouseId, SysWarehouse::getWarehouseName));

        // 添加国际化转换
        warehouseMap.putAll(convertWarehouseI18nNameById(warehouseIds));
        return warehouseMap;
    }

    /**
     * 仓库国际化名称转换
     *
     * @param list              需要转换的数据
     * @param warehouseTypeFunc 仓库类型字段
     * @param warehouseNameFunc 仓库名称字段
     * @param <T>               数据类型
     */
    public <T> void convertWarehouseI18nNameByType(List<T> list, ToIntFunction<T> warehouseTypeFunc, BiConsumer<T, String> warehouseNameFunc) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        // 如果是本地语言无需转换名称
        Locale locale = UserLocaleContextHolder.getLocale();
        if (LangEnum.localLanguage(locale.getLanguage())) {
            return;
        }

        for (T t : list) {
            int warehouseType = warehouseTypeFunc.applyAsInt(t);
            String i18nKey = WarehouseTypeEnum.getBuiltInI18nKeyByType(warehouseType);
            if (StringUtils.isEmpty(i18nKey)) {
                continue;
            }
            String warehouseI18nName = getSystemBuiltInWarehouseI18nName(warehouseType, locale);
            if (StringUtils.isNotBlank(warehouseI18nName)) {
                warehouseNameFunc.accept(t, warehouseI18nName);
            }
        }

    }

    /**
     * 获取系统内置仓库国际化名称
     *
     * @param warehouseType 仓库类型
     * @param locale        语言环境
     * @return 系统内置仓库国际化名称
     */
    private String getSystemBuiltInWarehouseI18nName(Integer warehouseType, Locale locale) {
        if (Objects.isNull(warehouseType)) {
            return StringUtils.EMPTY;
        }

        // 非系统内置，也直接返回名称
        String i18nKey = WarehouseTypeEnum.getI18nKeyByType(warehouseType);
        if (StringUtils.isBlank(i18nKey)) {
            return StringUtils.EMPTY;
        }
        return i18nConverter.convertConstant(i18nKey, locale);
    }
}
