package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationIssue;
import org.apache.ibatis.annotations.Mapper;

/**
 * ERP 历史迁移问题和对账差异 Mapper。
 *
 * <p>迁移问题记录归属全局迁移批次（{@code tenant_id=0/org_id=0}），读写不能按当前登录租户过滤，
 * 因此整个接口显式豁免租户拦截器。</p>
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface WmsMigrationIssueMapper extends BaseMapper<WmsMigrationIssue> {
}


