package com.huake.erp.business.dao.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 历史版本-采购订单相关产品信息 Mapper 接口
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Mapper
public interface BizPurchaseOrderProductVersionMapper extends BaseMapper<BizPurchaseOrderProductVersion> {

    /**
     * 根据版本ID分页查询产品信息（关联快照表获取完整产品信息）
     *
     * @param page      分页参数
     * @param versionId 版本ID
     * @return 产品分页列表
     */
    Page<BizPurchaseOrderProductVersion> getProductsByVersionId(Page<BizPurchaseOrderProductVersion> page,
                                                                @Param("versionId") Long versionId);

    /**
     * 根据版本ID查询全量产品信息（关联快照表获取完整产品信息）
     *
     * @param versionId 版本ID
     * @return 全量产品列表
     */
    List<BizPurchaseOrderProductVersion> getAllProductsByVersionId(@Param("versionId") Long versionId);

}
