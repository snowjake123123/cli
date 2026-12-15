package com.huake.erp.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.system.dao.ContactTypeFiledValueMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * 联系人联系方式字段值关联表(ContactTypeFiledValue)表服务实现类
 *
 * @author kimi
 * @since 2023-09-08
 */
@Service
public class ContactTypeFiledValueService extends ServiceImpl<ContactTypeFiledValueMapper, ContactTypeFiledValue> {

    /**
     * 批量保存联系人属性
     *
     * @param contactTypeFiledValues 联系人属性集合
     * @return int
     */
    public int saveAll(List<ContactTypeFiledValue> contactTypeFiledValues) {
        return this.baseMapper.insertBatch(contactTypeFiledValues);
    }

    public int deleteBatchByContactIds(List<Long> contactIds) {
        return this.baseMapper.deleteBatchByContactIds(contactIds);
    }

    /**
     * 查询是否有重复联系方式
     *
     * @param contactTypeFiledValues 查询重复的数据
     * @param ignoreContactIds       忽略的联系人id
     * @param orgId                  组织id
     */
    public List<ContactTypeFiledValue> getDuplicateContactTypeFiledValue(List<ContactTypeFiledValue> contactTypeFiledValues,
                                                                         Set<Long> ignoreContactIds, Long orgId, String moduleName, Long excludeModuleId) {
        return baseMapper.getDuplicateContactTypeFiledValue(contactTypeFiledValues, ignoreContactIds, orgId, moduleName, excludeModuleId);
    }

    /**
     * 查询与其他联系人的方式一样的数量
     *
     * @param contactTypeFiledValue 查询参数
     * @param excludeModuleId       排除的模块Id
     * @return {@link Long }
     */
    public Long countContactTypeFiledValue(ContactTypeFiledValue contactTypeFiledValue, Long excludeModuleId) {
        return baseMapper.countContactTypeFiledValue(contactTypeFiledValue, excludeModuleId);
    }
}
