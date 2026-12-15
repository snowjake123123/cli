package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysProductAttributeParam;
import com.huake.erp.system.dao.SysProductAttributeParamMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 产品属性规格参数枚举服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-10-11
 */
@Service
public class SysProductAttributeParamService extends ServiceImpl<SysProductAttributeParamMapper, SysProductAttributeParam> {

    @Transactional(rollbackFor = Exception.class)
    public void upsert(Long attributeId, List<SysProductAttributeParam> attributeParamList) {
        if (Objects.isNull(attributeId) || CollUtil.isEmpty(attributeParamList)) {
            return;
        }

        remove(new LambdaQueryWrapper<SysProductAttributeParam>()
                .eq(SysProductAttributeParam::getAttributeId, attributeId));

        attributeParamList.forEach(i -> i.setAttributeId(attributeId));
        saveBatch(attributeParamList);
    }
}
