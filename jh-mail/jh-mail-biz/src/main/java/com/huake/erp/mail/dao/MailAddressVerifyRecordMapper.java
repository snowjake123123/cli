package com.huake.erp.mail.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.entity.MailAddressVerifyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件地址有效性校验记录 Mapper 接口
 *
 * @author xiaokang
 * @since 2025-05-26
 */
@Mapper
public interface MailAddressVerifyRecordMapper extends JhBaseMapper<MailAddressVerifyRecord> {

    /**
     * 按邮箱地址主键原子插入或更新完整的校验结果。
     *
     * @param records 校验记录
     */
    void upsertBatch(@Param("records") List<MailAddressVerifyRecord> records);
}
