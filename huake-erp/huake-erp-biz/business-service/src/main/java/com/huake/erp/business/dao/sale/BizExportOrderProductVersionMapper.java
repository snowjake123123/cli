package com.huake.erp.business.dao.sale;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.sale.version.BizExportOrderProductVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 历史版本-出口订单产品信息 Mapper 接口
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Mapper
public interface BizExportOrderProductVersionMapper extends BaseMapper<BizExportOrderProductVersion> {


    /**
     * 根据版本id查询出口订单产品信息
     *
     * @param versionId 版本id
     * @return 出口订单产品信息列表
     */
    List<BizExportOrderProductVersion> getOrderProductByVersionId(@Param("versionId") Long versionId);
}
