package com.huake.erp.asset.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.entity.AssetReceiveOrder;
import com.huake.erp.asset.vo.req.AssetReceiveOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetReceiveOrderListResp;
import com.huake.erp.asset.vo.resp.AssetReceiveSelectResp;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 资产领用单 Mapper 接口
 * <p>
 * 查询方法上的 @AccessControl 按请求头 MenuKey 解析角色数据范围，写入 reqVo.userIdsPermission，
 * 由 AssetReceiveOrderMapper.xml 的 receivePermission 片段消费；总经理/未配置/范围为全部时不注入条件。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Mapper
public interface AssetReceiveOrderMapper extends JhBaseMapper<AssetReceiveOrder> {

    /**
     * 领用单分页（明细资产名称聚合由 Service 批量装配）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @AccessControl
    Page<AssetReceiveOrderListResp> findOrderPage(@Param("page") Page<AssetReceiveOrderListResp> page,
                                                  @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 制单人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单人
     */
    @AccessControl
    Page<SysUser> funnelPrepared(@Param("page") Page<SysUser> page, @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 制单部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选制单部门
     */
    @AccessControl
    Page<SysDept> funnelPreparedDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 领用人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选领用人
     */
    @AccessControl
    Page<SysUser> funnelReceiveUser(@Param("page") Page<SysUser> page, @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 领用部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选领用部门
     */
    @AccessControl
    Page<SysDept> funnelReceiveDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 使用人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选使用人
     */
    @AccessControl
    Page<SysUser> funnelUseUser(@Param("page") Page<SysUser> page, @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 使用部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选使用部门
     */
    @AccessControl
    Page<SysDept> funnelUseDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 资产分类漏斗（命中明细任一分类即返回）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选分类
     */
    @AccessControl
    Page<DownListVo> funnelCategory(@Param("page") Page<DownListVo> page, @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 归还单「关联领用单」放大镜：候选领用单分页（flowStatusList/returnStatusList 由 Service 强制为「审核通过 + 未归还完」）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @AccessControl
    Page<AssetReceiveSelectResp> findReturnablePage(@Param("page") Page<AssetReceiveSelectResp> page,
                                                    @Param("reqVo") AssetReceiveOrderPageVo reqVo);

    /**
     * 归还通过后按领用单全量重算归还状态（0 未归还 / 1 部分归还 / 2 全部归还）。
     * 刻意不写成「读老值 +1」的 Java 逻辑：两张归还单同时通过时，各自加一次会 double，
     * 而本语句由数据库按当时的明细求和一次算定，重复执行结果一致（幂等）
     *
     * @param receiveOrderId 领用单id
     * @param orgId          单据所属组织
     * @return 影响行数，0 表示该单不存在、不属于本组织或尚未审核通过
     */
    int recomputeReturnStatus(@Param("receiveOrderId") Long receiveOrderId, @Param("orgId") Long orgId);

    /**
     * 全景图/单据跳转的数据范围校验（组织 + 制单人∪创建人，条件与列表的 receivePermission 同源）
     *
     * @param reqVo 权限校验条件（orderId、orgId、userIdsPermission）
     * @return 是否有查看权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo reqVo);
}
