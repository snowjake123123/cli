package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInvObdRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存-出库记录(WmsInvObdRecord)表数据库访问层
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Mapper
public interface WmsInvObdRecordMapper extends BaseMapper<WmsInvObdRecord> {
}
