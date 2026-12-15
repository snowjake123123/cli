package com.huake.erp.wms.migration.adapter;

import com.huake.erp.wms.migration.enums.MigrationSourceKind;
import com.huake.erp.wms.migration.model.MigrationSourceScope;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ERP 历史迁移来源阶段和单据类型固定注册表。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Component
public class LegacyBillAdapterRegistry {

    private final Map<String, MigrationSourceStageAdapter> adapters;

    /**
     * 根据 Spring 中已声明的适配器建立不可变注册表，并拒绝重复范围。
     *
     * @param stageAdapters 来源阶段适配器
     */
    public LegacyBillAdapterRegistry(List<MigrationSourceStageAdapter> stageAdapters) {
        Map<String, MigrationSourceStageAdapter> registered = new LinkedHashMap<>();
        for (MigrationSourceStageAdapter adapter : stageAdapters) {
            for (Integer billType : adapter.supportedBillTypes()) {
                String key = key(adapter.sourceKind(), billType);
                if (registered.putIfAbsent(key, adapter) != null) {
                    throw new IllegalStateException("迁移来源适配器重复注册: " + key);
                }
            }
        }
        this.adapters = Collections.unmodifiableMap(registered);
    }

    /**
     * 获取指定来源范围的适配器，未注册时立即失败。
     *
     * @param sourceKind 来源阶段
     * @param billType   单据类型
     * @return 已注册适配器
     */
    public MigrationSourceStageAdapter requireAdapter(MigrationSourceKind sourceKind, Integer billType) {
        MigrationSourceStageAdapter adapter = adapters.get(key(sourceKind, billType));
        if (adapter == null) {
            throw new IllegalArgumentException("SOURCE_BILL_TYPE_UNSUPPORTED: " + key(sourceKind, billType));
        }
        return adapter;
    }

    /**
     * 获取已经固定注册的来源范围。
     *
     * @return 来源范围键集合
     */
    public Set<String> supportedScopes() {
        return adapters.keySet();
    }

    /**
     * 查找生产来源中尚未注册的范围。
     *
     * @param productionScopes 生产实际来源范围
     * @return 未支持范围
     */
    public List<MigrationSourceScope> unsupportedScopes(Collection<MigrationSourceScope> productionScopes) {
        if (productionScopes == null) {
            return List.of();
        }
        return productionScopes.stream()
                .filter(scope -> !adapters.containsKey(key(scope.getSourceKind(), scope.getBillType())))
                .collect(Collectors.toList());
    }

    private String key(MigrationSourceKind sourceKind, Integer billType) {
        return key(sourceKind == null ? null : sourceKind.name(), billType);
    }

    private String key(String sourceKind, Integer billType) {
        return String.valueOf(sourceKind) + ":" + String.valueOf(billType);
    }
}

