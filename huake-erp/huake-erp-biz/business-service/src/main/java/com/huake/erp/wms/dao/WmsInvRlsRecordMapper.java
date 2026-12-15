package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInvRlsRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存-解冻记录(WmsInvRlsRecord)表数据库访问层
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Mapper
public interface WmsInvRlsRecordMapper extends BaseMapper<WmsInvRlsRecord> {

}

