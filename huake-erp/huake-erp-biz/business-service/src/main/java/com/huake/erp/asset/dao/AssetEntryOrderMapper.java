package com.huake.erp.asset.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.entity.AssetEntryOrder;
import com.huake.erp.asset.vo.req.AssetEntryOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetEntryOrderListResp;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 资产入库单 Mapper 接口
 * <p>
 * 查询方法上的 @AccessControl 按请求头 MenuKey 解析角色数据范围，写入 reqVo.userIdsPermission，
 * 由 AssetEntryOrderMapper.xml 的 entryPermission 片段消费；总经理/未配置/范围为全部时不注入条件。
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Mapper
public interface AssetEntryOrderMapper extends JhBaseMapper<AssetEntryOrder> {

    /**
     * 入库单分页（明细资产名称聚合由 Service 批量装配）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @AccessControl
    Page<AssetEntryOrderListResp> findOrderPage(@Param("page") Page<AssetEntryOrderListResp> page,
                                                @Param("reqVo") AssetEntryOrderPageVo reqVo);

    /**
     * 制单人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单人
     */
    @AccessControl
    Page<SysUser> funnelPrepared(@Param("page") Page<SysUser> page, @Param("reqVo") AssetEntryOrderPageVo reqVo);

    /**
     * 制单部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单部门
     */
    @AccessControl
    Page<SysDept> funnelPreparedDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetEntryOrderPageVo reqVo);

    /**
     * 验收人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选验收人
     */
    @AccessControl
    Page<SysUser> funnelAcceptUser(@Param("page") Page<SysUser> page, @Param("reqVo") AssetEntryOrderPageVo reqVo);

    /**
     * 验收部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选验收部门
     */
    @AccessControl
    Page<SysDept> funnelAcceptDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetEntryOrderPageVo reqVo);

    /**
     * 全景图/单据跳转的数据范围校验（组织 + 制单人∪创建人，条件与列表的 entryPermission 同源）
     *
     * @param reqVo 权限校验条件（orderId、orgId、userIdsPermission）
     * @return 是否有查看权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo reqVo);
}
