package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Maps;
import com.huake.erp.wms.dao.WmsOutQualityInspectionSourceProducerMapper;
import com.huake.erp.wms.entity.WmsOutQualityInspectionSourceProducer;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 出库检验单源制单人表 服务实现类
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Service
public class WmsOutQualityInspectionSourceProducerService
        extends ServiceImpl<WmsOutQualityInspectionSourceProducerMapper, WmsOutQualityInspectionSourceProducer> {

    /**
     * 根据出库检验单主键获取源制单人信息
     *
     * @param inspectionIds 出库检验单id集合
     * @return 出库检验单：源制单人信息
     */
    public Map<Long, List<String>> getProducerMapByInspectionIds(
            List<Long> inspectionIds) {
        List<WmsOutQualityInspectionSourceProducer> list = getProducerByInspectionIds(inspectionIds);
        if (CollUtil.isEmpty(list)) {
            return Maps.newHashMap();
        }
        Map<Long, List<WmsOutQualityInspectionSourceProducer>> map = list.stream()
                .collect(Collectors.groupingBy(WmsOutQualityInspectionSourceProducer::getInspectionId));
        Map<Long, List<String>> result = Maps.newHashMap();
        for (Map.Entry<Long, List<WmsOutQualityInspectionSourceProducer>> entry : map.entrySet()) {
            List<String> value = entry.getValue().stream()
                    .map(WmsOutQualityInspectionSourceProducer::getSourceBillUserName).toList();
            result.put(entry.getKey(), value);
        }
        return result;
    }

    /**
     * 根据出库检验单主键获取源制单人信息
     *
     * @param inspectionIds 出库检验单id集合
     * @return 源制单人信息
     */
    public List<WmsOutQualityInspectionSourceProducer> getProducerByInspectionIds(List<Long> inspectionIds) {
        LambdaQueryWrapper<WmsOutQualityInspectionSourceProducer> queryWrapper =
                new LambdaQueryWrapper<WmsOutQualityInspectionSourceProducer>()
                        .in(WmsOutQualityInspectionSourceProducer::getInspectionId, inspectionIds);
        return list(queryWrapper);
    }
}
