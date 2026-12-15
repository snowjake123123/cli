package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.common.entity.BizBillMigrationRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 跟进记录迁移单 Mapper 接口
 */
@Mapper
public interface BizBillMigrationRecordMapper extends BaseMapper<BizBillMigrationRecord> {

    /**
     * 根据迁移单ID查询（忽略租户过滤，支持跨租户审批回调）
     *
     * @param migrationId 迁移单ID
     * @return 迁移单实体
     */
    @InterceptorIgnore(tenantLine = "true")
    BizBillMigrationRecord selectByMigrationId(@Param("migrationId") Long migrationId);

    /**
     * 统计当日该组织已创建的迁移单数量，用于生成按日按组织自增的流水号
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 当日该组织迁移单数量
     */
    @InterceptorIgnore(tenantLine = "true")
    int countTodayByOrgId(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);
}
