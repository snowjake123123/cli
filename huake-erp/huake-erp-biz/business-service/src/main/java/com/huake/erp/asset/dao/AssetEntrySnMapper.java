package com.huake.erp.asset.dao;

import com.huake.erp.asset.entity.AssetEntrySn;
import com.huake.erp.base.mapper.JhBaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 入库件级SN（逐件建档+幂等） Mapper 接口
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Mapper
public interface AssetEntrySnMapper extends JhBaseMapper<AssetEntrySn> {

}
