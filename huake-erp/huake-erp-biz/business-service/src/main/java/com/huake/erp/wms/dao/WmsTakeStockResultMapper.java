package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-06
 */
@Mapper
public interface WmsTakeStockResultMapper extends BaseMapper<WmsInventoryCheckPdDetails> {
    @InterceptorIgnore(tenantLine = "true")
    int updateDetail(WmsInventoryCheckPdDetails detail);
}
