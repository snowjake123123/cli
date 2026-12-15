package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInventoryLock;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存-仓库锁定(WmsInventoryLock) 数据库访问层
 *
 * @author wangkai
 * @since 2023-05-10
 */
@Mapper
public interface WmsInventoryLockMapper extends BaseMapper<WmsInventoryLock> {

}

