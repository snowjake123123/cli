package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysProductAttributeUnit;
import com.huake.erp.system.dao.SysProductAttributeUnitMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 产品属性单位表 服务实现类
 *
 * @author heyangyang
 * @since 2024-10-28
 */
@Service
public class SysProductAttributeUnitService extends ServiceImpl<SysProductAttributeUnitMapper, SysProductAttributeUnit> {

    /**
     * 批量插入或更新产品属性单位
     *
     * @param attributeId           产品属性单位id
     * @param attributeUnitNameList 产品属性单位名称
     */
    @Transactional(rollbackFor = Exception.class)
    public void upsert(Long attributeId, List<SysProductAttributeUnit> attributeUnitNameList) {
        if (Objects.nonNull(attributeId)) {
            this.remove(new LambdaQueryWrapper<SysProductAttributeUnit>()
                    .eq(SysProductAttributeUnit::getAttributeId, attributeId));
        }

        if (CollUtil.isEmpty(attributeUnitNameList)) {
            return;
        }

        // 批量新增单位名称集合
        attributeUnitNameList.forEach(i -> i.setAttributeId(attributeId));
        baseMapper.insertBatchSomeColumn(attributeUnitNameList);
    }
}
