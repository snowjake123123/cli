package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsTransferInOrder;
import com.huake.erp.wms.vo.resp.WmsTransferInProductRespVo;
import com.huake.erp.wms.vo.search.WmsTransferOrderSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 库存调拨入库单(WmsTransferInOrder)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Mapper
public interface WmsTransferInOrderMapper extends BaseMapper<WmsTransferInOrder> {

    /**
     * 通过ID查询单条数据
     *
     * @param orderId 主键
     * @return 实例对象
     */
    WmsTransferInOrder queryById(@Param("orderId") Long orderId);

    /**
     * 查询库存调拨入库单分页数据
     *
     * @param searchVo 查询条件
     * @param page     分页对象
     * @return 对象列表
     */
    @DataScope(tableAlias = "wtio", tableColumn = "create_by")
    Page<WmsTransferInOrder> getPage(Page<WmsTransferInOrder> page, @Param("condition") WmsTransferOrderSearchVo searchVo);

    /**
     * 查询库存调拨入库单权限
     *
     * @param permissionVo 权限查询条件
     * @return 权限结果
     */
    @DataScope(tableAlias = "wtio", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("condition") BizOrderPermissionVo permissionVo);
    /**
     * 调拨入库产品分页：以调拨出库实际货源明细为主表，同一 SKU 多批次拆行
     *
     * @param page               分页对象
     * @param orgId              组织 ID
     * @param transferOutOrderId 关联调拨出库单 ID
     * @param batchEnabled       是否启用批次管理
     * @param searchVo           数据权限条件
     * @return 分页结果
     */
    @DataScope(tableAlias = "wtio", tableColumn = "create_by")
    Page<WmsTransferInProductRespVo> getTransferInPrdDetailPage(Page<WmsTransferInProductRespVo> page,
            @Param("orgId") Long orgId, @Param("transferOutOrderId") Long transferOutOrderId,
            @Param("batchEnabled") boolean batchEnabled,
            @Param("condition") WmsTransferOrderSearchVo searchVo);


    /**
     * 跨租户查询指定调拨出库单下游、状态为未完成/执行中的调拨入库单（TX-100 迁移重建专用）。
     *
     * @param sourceOrderIds 调拨出库单 ID 集合
     * @return 下游调拨入库单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    java.util.List<WmsTransferInOrder> selectActiveDownstreamBySourceOrderIds(
            @Param("sourceOrderIds") java.util.List<Long> sourceOrderIds);
}
