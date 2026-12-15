package com.huake.erp.business.dao.sale;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.sale.version.BizExportOrderBaseVersion;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 历史版本-出口订单基础信息 Mapper 接口
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Mapper
public interface BizExportOrderBaseVersionMapper extends BaseMapper<BizExportOrderBaseVersion> {

    @Delete("DELETE FROM biz_export_order_base_version WHERE version_id = #{versionId}")
    int physicalDeleteByVersionId(@Param("versionId") Long versionId);
}
