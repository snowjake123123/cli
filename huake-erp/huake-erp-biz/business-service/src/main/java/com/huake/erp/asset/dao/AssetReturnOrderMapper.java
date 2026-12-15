package com.huake.erp.asset.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.entity.AssetReturnOrder;
import com.huake.erp.asset.vo.req.AssetReturnOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetReturnOrderListResp;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 资产归还单 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Mapper
public interface AssetReturnOrderMapper extends JhBaseMapper<AssetReturnOrder> {

    /**
     * 归还单分页（明细资产名称聚合由 Service 批量装配）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @AccessControl
    Page<AssetReturnOrderListResp> findOrderPage(@Param("page") Page<AssetReturnOrderListResp> page,
                                                 @Param("reqVo") AssetReturnOrderPageVo reqVo);

    /**
     * 制单人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单人
     */
    @AccessControl
    Page<SysUser> funnelPrepared(@Param("page") Page<SysUser> page, @Param("reqVo") AssetReturnOrderPageVo reqVo);

    /**
     * 制单部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单部门
     */
    @AccessControl
    Page<SysDept> funnelPreparedDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetReturnOrderPageVo reqVo);

    /**
     * 归还人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选归还人
     */
    @AccessControl
    Page<SysUser> funnelReturnUser(@Param("page") Page<SysUser> page, @Param("reqVo") AssetReturnOrderPageVo reqVo);

    /**
     * 归还部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选归还部门
     */
    @AccessControl
    Page<SysDept> funnelReturnDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetReturnOrderPageVo reqVo);

    /**
     * 接收人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选接收人
     */
    @AccessControl
    Page<SysUser> funnelReceiver(@Param("page") Page<SysUser> page, @Param("reqVo") AssetReturnOrderPageVo reqVo);

    /**
     * 资产分类漏斗（命中明细任一分类即返回）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选分类
     */
    @AccessControl
    Page<DownListVo> funnelCategory(@Param("page") Page<DownListVo> page, @Param("reqVo") AssetReturnOrderPageVo reqVo);

    /**
     * 全景图/单据跳转的数据范围校验（组织 + 制单人∪创建人，条件与列表的 returnPermission 同源）
     *
     * @param reqVo 权限校验条件（orderId、orgId、userIdsPermission）
     * @return 是否有查看权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo reqVo);
}
