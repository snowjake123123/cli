package com.huake.erp.asset.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.entity.AssetPurchaseOrder;
import com.huake.erp.asset.vo.req.AssetPurchaseOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetPurchaseOrderListResp;
import com.huake.erp.asset.vo.resp.AssetPurchaseSelectResp;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 资产采购单 Mapper 接口
 * <p>
 * 查询方法上的 @AccessControl 按请求头 MenuKey 解析角色数据范围，写入 reqVo.userIdsPermission，
 * 由 AssetPurchaseOrderMapper.xml 的 purchasePermission 片段消费；总经理/未配置/范围为全部时不注入条件。
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Mapper
public interface AssetPurchaseOrderMapper extends JhBaseMapper<AssetPurchaseOrder> {

    /**
     * 采购单分页（明细资产名称聚合由 Service 批量装配）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @AccessControl
    Page<AssetPurchaseOrderListResp> findOrderPage(@Param("page") Page<AssetPurchaseOrderListResp> page,
                                                   @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 制单人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单人
     */
    @AccessControl
    Page<SysUser> funnelPrepared(@Param("page") Page<SysUser> page, @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 制单部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单部门
     */
    @AccessControl
    Page<SysDept> funnelPreparedDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 需求人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选需求人
     */
    @AccessControl
    Page<SysUser> funnelRequireUser(@Param("page") Page<SysUser> page, @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 需求人部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选需求人部门
     */
    @AccessControl
    Page<SysDept> funnelRequireDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 供应商漏斗（按供应商名称去重，空值出一条「空」哨兵）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选供应商名称
     */
    @AccessControl
    Page<String> funnelSupplier(@Param("page") Page<String> page, @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 资产分类漏斗（命中明细任一分类即返回）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选分类
     */
    @AccessControl
    Page<DownListVo> funnelCategory(@Param("page") Page<DownListVo> page, @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 入库单放大镜：候选采购单分页（flowStatusList/entryStatusList 由 Service 强制为「审核通过 + 未全部入库」）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @AccessControl
    Page<AssetPurchaseSelectResp> findSelectablePage(@Param("page") Page<AssetPurchaseSelectResp> page,
                                                      @Param("reqVo") AssetPurchaseOrderPageVo reqVo);

    /**
     * 全景图/单据跳转的数据范围校验（组织 + 制单人∪创建人，条件与列表的 purchasePermission 同源）
     *
     * @param reqVo 权限校验条件（orderId、orgId、userIdsPermission）
     * @return 是否有查看权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo reqVo);
}
