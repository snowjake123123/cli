package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DataRelateTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.system.entity.SysBuildInDataRelate;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.dao.SysBuildInDataRelateMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 租户内置数据引用表(SysBuildInDataRelate)表服务实现类
 *
 * @author kimi
 * @since 2023-09-14
 */
@Service
public class SysBuildInDataRelateService extends ServiceImpl<SysBuildInDataRelateMapper, SysBuildInDataRelate> {
    public void editRelatedStatus(Integer status, Map<Long, Integer> sortMap, DataRelateTypeEnum dataTypeEnum) {
        if (CollUtil.isEmpty(sortMap)) {
            return;
        }
        int dataType = dataTypeEnum.getValue();
        SecurityUserInfo user = SecurityUtil.getUser();
        LambdaQueryWrapper<SysBuildInDataRelate> queryWrapper = new LambdaQueryWrapper<SysBuildInDataRelate>()
                .in(SysBuildInDataRelate::getDataId, sortMap.keySet())
                .eq(SysBuildInDataRelate::getTenantId, user.getTenantId())
                .eq(SysBuildInDataRelate::getDataType, dataType);
        if (dataType != NumberConstants.ZERO) {
            queryWrapper
                    .eq(SysBuildInDataRelate::getOrgId, user.getOrgId());
        }
        List<SysBuildInDataRelate> buildInDataRelates = baseMapper.selectList(queryWrapper);
        Map<Long, SysBuildInDataRelate> buildInDataRelateMap = buildInDataRelates.stream()
                .collect(Collectors.toMap(SysBuildInDataRelate::getDataId, Function.identity()));
        baseMapper.delete(queryWrapper);
        baseMapper.insertBatchSomeColumn(CollUtil.trans(sortMap.keySet(), id -> {
            if (buildInDataRelateMap.containsKey(id)) {
                SysBuildInDataRelate relate = buildInDataRelateMap.get(id);
                relate.setIsEnabled(status);
                return relate;
            }
            SysBuildInDataRelate relate = new SysBuildInDataRelate();
            relate.setIsEnabled(status);
            relate.setDataId(id);
            relate.setSort(sortMap.get(id));
            relate.setDataType(dataType);
            relate.setId(IdWorker.getId());
            relate.setTenantId(user.getTenantId());
            if (dataType != NumberConstants.ZERO) {
                relate.setOrgId(user.getOrgId());
            }
            return relate;
        }).stream().toList());
    }

    public void editSort(Map<Long, Integer> sortMap,
                         List<Long> mIdList, DataRelateTypeEnum dataTypeEnum) {
        Integer dataType = dataTypeEnum.getValue();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 删除
        LambdaQueryWrapper<SysBuildInDataRelate> queryWrapper = new LambdaQueryWrapper<SysBuildInDataRelate>()
                .in(SysBuildInDataRelate::getDataId, mIdList)
                .eq(SysBuildInDataRelate::getTenantId, user.getTenantId())
                .eq(SysBuildInDataRelate::getDataType, dataType);
        if (dataType != NumberConstants.ZERO) {
            queryWrapper
                    .eq(SysBuildInDataRelate::getOrgId, user.getOrgId());
        }
        List<SysBuildInDataRelate> buildInDataRelates = baseMapper.selectList(queryWrapper);
        Map<Long, SysBuildInDataRelate> buildInDataRelateMap = buildInDataRelates.stream()
                .collect(Collectors.toMap(SysBuildInDataRelate::getDataId, Function.identity(), (s1, s2) -> s2));
        baseMapper.delete(queryWrapper);
        // 新增
        baseMapper.insertBatchSomeColumn(CollUtil.trans(mIdList, id -> {
            if (buildInDataRelateMap.containsKey(id)) {
                SysBuildInDataRelate relate = buildInDataRelateMap.get(id);
                relate.setSort(sortMap.getOrDefault(id, NumberConstants.ZERO));
                return relate;
            }
            SysBuildInDataRelate relate = new SysBuildInDataRelate();
            relate.setIsEnabled(EnableDisableEnum.ENABLE.getValue());
            relate.setDataId(id);
            relate.setDataType(dataType);
            relate.setId(IdWorker.getId());
            relate.setTenantId(user.getTenantId());
            if (dataType != NumberConstants.ZERO) {
                relate.setOrgId(user.getOrgId());
            }
            relate.setSort(sortMap.getOrDefault(id, NumberConstants.ZERO));
            return relate;
        }).stream().toList());
    }
}
