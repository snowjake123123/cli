package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.mail.dao.MailAddressVerifyRecordMapper;
import com.huake.erp.mail.entity.MailAddressVerifyRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * 邮箱校验结果写入服务
 *
 * @author sunxk
 * @since 2026-12-01
 */
@Service
public class MailAddressVerifyRecordWriter {

    private static final int WRITE_BATCH_SIZE = 500;

    @Resource
    private MailAddressVerifyRecordMapper recordMapper;

    /**
     * 将同一次校验的写入保留在一个事务内，分批限制 SQL 长度。
     *
     * @param records 已按邮箱地址排序的完整校验结果
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveResults(List<MailAddressVerifyRecord> records) {
        for (List<MailAddressVerifyRecord> batch : CollUtil.split(records, WRITE_BATCH_SIZE)) {
            recordMapper.upsertBatch(batch);
        }
    }
}
