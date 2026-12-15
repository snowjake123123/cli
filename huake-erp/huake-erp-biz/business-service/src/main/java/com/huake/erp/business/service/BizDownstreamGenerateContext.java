package com.huake.erp.business.service;

import lombok.Getter;

import java.util.List;
import java.util.Map;

/**
 * 下游单据生成准备数据。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Getter
public class BizDownstreamGenerateContext {

    private final BizDownstreamSourceData source;
    private final Map<Long, List<BizDownstreamMaterialData>> materialGroups;

    /**
     * 创建下游生成上下文。
     *
     * @param source         源单数据
     * @param materialGroups 辅料供应商分组
     */
    public BizDownstreamGenerateContext(BizDownstreamSourceData source,
                                        Map<Long, List<BizDownstreamMaterialData>> materialGroups) {
        this.source = source;
        this.materialGroups = materialGroups;
    }
}
