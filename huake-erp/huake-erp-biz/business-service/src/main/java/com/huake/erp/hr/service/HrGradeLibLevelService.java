package com.huake.erp.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.HrGradeLibLevelMapper;
import com.huake.erp.hr.entity.HrGradeLibLevel;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 标准库与职级关联表 服务实现类
 *
 * @author lwk
 * @since 2026-06-22
 */
@Service
public class HrGradeLibLevelService extends ServiceImpl<HrGradeLibLevelMapper, HrGradeLibLevel> {

    /**
     * 根据标准库ID列表和类型，查询关联的职级ID分组映射
     *
     * @param libIds 标准库ID列表
     * @param type   类型：1-入围标准，2-关键维度
     * @return key=libId, value=levelId列表
     */
    public Map<Long, List<Long>> getLibLevelIdMap(List<Long> libIds, Integer type) {
        if (CollectionUtils.isEmpty(libIds)) {
            return Collections.emptyMap();
        }
        List<HrGradeLibLevel> relations = list(new LambdaQueryWrapper<HrGradeLibLevel>()
                .in(HrGradeLibLevel::getLibId, libIds)
                .eq(HrGradeLibLevel::getType, type));
        if (CollectionUtils.isEmpty(relations)) {
            return Collections.emptyMap();
        }
        return relations.stream()
                .collect(Collectors.groupingBy(HrGradeLibLevel::getLibId,
                        Collectors.mapping(HrGradeLibLevel::getLevelId, Collectors.toList())));
    }
}
