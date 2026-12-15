package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmOperationRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户操作记录表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Mapper
public interface CrmOperationRecordLogMapper extends BaseMapper<CrmOperationRecord> {

    /**
     * 批量新增
     *
     * @param insertBatch 需要新增的数据
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("batch") List<CrmOperationRecord> insertBatch);
}
