package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.vo.req.SysWarehouseReqVo;
import com.huake.erp.model.system.vo.req.SysWarehouseSelVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author code-y
 * @version 1.0
 * @since 2022-11-23 16:07
 */
@Mapper
public interface SysWarehouseMapper extends JhBaseMapper<SysWarehouse> {

    /**
     * 查询仓库信息列表
     *
     * @param sysWarehouseReqVo 查询参数
     * @param page              分页模型
     * @return 仓库信息列表
     */
    Page<SysWarehousePageVo> findList(Page<SysWarehousePageVo> page, @Param("warehouse") SysWarehouseReqVo sysWarehouseReqVo);

    /**
     * 查询单条仓库信息
     *
     * @param warehouseId 仓库id
     * @return 仓库信息
     */
    SysWarehousePageVo findById(@Param("warehouseId") Long warehouseId, @Param("orgId") Long orgId);

    /**
     * 查询仓库信息
     *
     * @param whsIdList 仓库id list
     * @return 仓库信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysWarehouse> findByIds(@Param("whsIdList") List<Long> whsIdList);

    /**
     * 查询仓库信息
     *
     * @param nameList 仓库名称 list
     * @param orgId    组织id
     * @return 仓库信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysWarehouse> findByNames(@Param("nameList") List<String> nameList,
                                   @Param("orgId") Long orgId);

    /**
     * 批量操作仓库启用或禁用
     *
     * @param idList          主键集合
     * @param warehouseStatus 操作状态
     * @return 操作是否成功
     */
    int enableOrDisable(@Param("idList") List<String> idList, @Param("warehouseStatus") Integer warehouseStatus);

    /**
     * 查询仓库信息列表
     *
     * @param sysWarehouseSel 查询条件
     * @return 操作是否成功
     */
    List<SysWarehouse> selectListBySysWarehouseSelVo(SysWarehouseSelVo sysWarehouseSel);

    /**
     * 获取存在赠品/次品库的组织信息
     *
     * @return 存在初始化的组织信息
     */

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectExistsInitWarehouse();

    long selectIsCheck(@Param("warehouseId") Long warehouseId, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<String> findByCodes(@Param("orgId") Long orgId);
}
