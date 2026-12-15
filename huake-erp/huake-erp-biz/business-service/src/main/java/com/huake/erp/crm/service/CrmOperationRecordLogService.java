package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmOperationRecordLogMapper;
import com.huake.erp.crm.entity.CrmOperationRecord;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 客户操作记录表 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Service
public class CrmOperationRecordLogService extends ServiceImpl<CrmOperationRecordLogMapper, CrmOperationRecord> {

    /**
     * 批量新增数据
     *
     * @param insertBatch 新增的数据
     */
    public void insertBatch(List<CrmOperationRecord> insertBatch) {
        if (CollUtil.isEmpty(insertBatch)) {
            return;
        }
        baseMapper.insertBatch(insertBatch);
    }
}
