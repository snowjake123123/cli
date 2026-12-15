package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsTransferOutOrder;
import com.huake.erp.wms.vo.search.WmsTransferOrderSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 库存调拨出库单(WmsTransferOutOrder)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Mapper
public interface WmsTransferOutOrderMapper extends BaseMapper<WmsTransferOutOrder> {

    /**
     * 通过ID查询单条数据
     *
     * @param orderId 主键
     * @return 实例对象
     */
    WmsTransferOutOrder queryById(@Param("orderId") Long orderId);


    /**
     * 查询数据
     *
     * @param page     分页信息
     * @param searchVo 查询条件
     * @return 对象列表
     */
    @DataScope(tableAlias = "wtoo", tableColumn = "create_by")
    Page<WmsTransferOutOrder> getPage(Page<WmsTransferOutOrder> page,
                                      @Param("condition") WmsTransferOrderSearchVo searchVo);

    /**
     * 查询是否是全景权限
     *
     * @param permissionVo 权限条件
     * @return 是否是全景权限
     */
    @DataScope(tableAlias = "wtoo", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("condition") BizOrderPermissionVo permissionVo);

    /**
     * 跨租户按主键集合批量查询调拨出库单（TX-100 迁移重建专用，忽略租户拦截）。
     *
     * @param orderIds 调拨出库单 ID 集合
     * @return 调拨出库单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    java.util.List<WmsTransferOutOrder> selectOrdersIgnoreTenant(@Param("orderIds") java.util.List<Long> orderIds);
}
