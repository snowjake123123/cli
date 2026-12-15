package com.huake.erp.business.dao.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.purchase.version.BizProductPackSnapshotVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 历史版本-订单产品包装快照 Mapper 接口
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Mapper
public interface BizProductPackSnapshotVersionMapper extends BaseMapper<BizProductPackSnapshotVersion> {

}
