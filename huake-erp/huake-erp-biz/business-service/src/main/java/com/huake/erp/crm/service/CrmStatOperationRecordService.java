package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmStatOperationRecordMapper;
import com.huake.erp.crm.entity.CrmStatOperationRecord;
import com.huake.erp.crm.enums.CustomerStatOperationRecordEnum;
import org.apache.commons.compress.utils.Lists;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 客户统计记录表表 服务实现类
 *
 * @author heyangyang
 * @since 2023-08-30
 */
@Service
public class CrmStatOperationRecordService extends ServiceImpl<CrmStatOperationRecordMapper, CrmStatOperationRecord>
        implements IService<CrmStatOperationRecord> {

    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 新增统计客户操作记录
     *
     * @param customerIds 客户id集合
     * @param userIds     用户id集合
     * @param orgId       组织id
     * @param tenantId    租户id
     */
    public void insertBatch(List<Long> customerIds, List<Long> userIds, Long orgId, Long tenantId,
                            CustomerStatOperationRecordEnum recordEnum) {
        if (CollUtil.isEmpty(customerIds) || CollUtil.isEmpty(userIds)) {
            return;
        }

        threadPoolTaskExecutor.execute(() -> {
            List<CrmStatOperationRecord> insertBatch = Lists.newArrayList();
            Date date = new Date();
            for (Long customerId : customerIds) {
                for (Long userId : userIds) {
                    CrmStatOperationRecord r = new CrmStatOperationRecord();
                    r.setUserId(userId);
                    r.setCustomerId(customerId);
                    r.setOperationType(recordEnum.getKey());
                    r.setCreateTime(date);
                    r.setOrgId(orgId);
                    r.setTenantId(tenantId);
                    r.setStatOperationRecordId(IdWorker.getId(r));
                    insertBatch.add(r);
                }
            }
            saveBatch(insertBatch);

        });
    }

    /**
     * 批量新增数据
     *
     * @param insertBatch 批量新增数据
     */
    public void insertBatch(List<CrmStatOperationRecord> insertBatch) {
        if (CollUtil.isEmpty(insertBatch)) {
            return;
        }
        saveBatch(insertBatch);
    }

}
