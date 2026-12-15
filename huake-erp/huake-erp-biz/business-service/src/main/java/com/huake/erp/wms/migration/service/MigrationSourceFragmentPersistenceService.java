package com.huake.erp.wms.migration.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.migration.dao.WmsMigrationSourceFragmentMapper;
import com.huake.erp.wms.migration.entity.WmsMigrationSourceFragment;
import org.springframework.stereotype.Service;

/**
 * ERP 来源分片批量持久化服务。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Service
public class MigrationSourceFragmentPersistenceService
        extends ServiceImpl<WmsMigrationSourceFragmentMapper, WmsMigrationSourceFragment>
        implements IService<WmsMigrationSourceFragment> {
}

