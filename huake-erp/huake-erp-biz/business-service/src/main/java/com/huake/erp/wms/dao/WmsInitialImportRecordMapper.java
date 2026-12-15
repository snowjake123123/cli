package com.huake.erp.wms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wms.entity.WmsInitialImportRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 期初库存导入行记录(WmsInitialImportRecord)表数据库访问层。
 * 批量插入使用 JhBaseMapper 的 insertBatchSomeColumn；列表查询见 BizImportBatchMapper.getImportInvData。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Mapper
public interface WmsInitialImportRecordMapper extends JhBaseMapper<WmsInitialImportRecord> {

}
