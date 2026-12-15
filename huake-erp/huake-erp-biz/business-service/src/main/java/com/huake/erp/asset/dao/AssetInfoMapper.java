package com.huake.erp.asset.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.entity.AssetInfo;
import com.huake.erp.asset.vo.req.AssetInfoPageVo;
import com.huake.erp.asset.vo.resp.AssetInfoDisposeRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoEntryRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoListResp;
import com.huake.erp.asset.vo.resp.AssetInfoPurchaseRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoReceiveRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoReturnRecordResp;
import com.huake.erp.asset.vo.resp.AssetInfoStatisticsResp;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 资产档案 Mapper 接口
 * <p>
 * 档案不走角色数据权限（不挂 @AccessControl），可见性 = 组织 + 分类授权
 * （分类授权可见集由 Service 在 prepareQuery 里写入 reqVo.authCategoryIds，XML 的 assetWhere 消费）。
 *
 * @author heyangyang
 * @since 2026-10-12
 */
@Mapper
public interface AssetInfoMapper extends JhBaseMapper<AssetInfo> {

    /**
     * 档案分页（四表 join，分类名称由 Service 批量装配）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 分页数据
     */
    Page<AssetInfoListResp> findAssetPage(@Param("page") Page<AssetInfoListResp> page,
                                          @Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 统计卡（与分页同一套条件）
     *
     * @param reqVo 查询条件
     * @return 统计结果
     */
    AssetInfoStatisticsResp statistics(@Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 使用人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选使用人
     */
    Page<SysUser> funnelUseUser(@Param("page") Page<SysUser> page, @Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 使用部门漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选使用部门
     */
    Page<SysDept> funnelUseDept(@Param("page") Page<SysDept> page, @Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 创建人漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选创建人
     */
    Page<SysUser> funnelCreator(@Param("page") Page<SysUser> page, @Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 资产分类漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选分类（id + 名称）
     */
    Page<DownListVo> funnelCategory(@Param("page") Page<DownListVo> page, @Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 存放地点漏斗
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选地点
     */
    Page<String> funnelLocation(@Param("page") Page<String> page, @Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 供应商漏斗（按采购信息表的供应商名称去重，空值出一条「空」哨兵）
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 候选供应商名称
     */
    Page<String> funnelSupplier(@Param("page") Page<String> page, @Param("reqVo") AssetInfoPageVo reqVo);

    /**
     * 采购记录页签（按主键回溯来源采购单与其采购明细，最多 1 条）
     * <p>
     * 记录页签的详情闸门（AssetDataScopeService.requireAssetInfoForRead）只判组织，此处同样按组织锚定。
     *
     * @param assetId 档案id
     * @param orgId   档案所属组织
     * @return 采购记录
     */
    List<AssetInfoPurchaseRecordResp> selectPurchaseRecord(@Param("assetId") Long assetId,
                                                           @Param("orgId") Long orgId);

    /**
     * 入库记录页签（按主键回溯来源入库单与其入库明细，最多 1 条）
     *
     * @param assetId 档案id
     * @param orgId   档案所属组织
     * @return 入库记录
     */
    List<AssetInfoEntryRecordResp> selectEntryRecord(@Param("assetId") Long assetId,
                                                     @Param("orgId") Long orgId);

    /**
     * 领用记录页签（按资产反查已审批领用明细，同一件资产可多次领用故为多条）
     *
     * @param assetId 档案id
     * @param orgId   档案所属组织
     * @return 领用记录
     */
    List<AssetInfoReceiveRecordResp> selectReceiveRecord(@Param("assetId") Long assetId,
                                                         @Param("orgId") Long orgId);

    /**
     * 归还记录页签（按资产反查已审批归还明细，同一件资产可多次归还故为多条）
     *
     * @param assetId 档案id
     * @param orgId   档案所属组织
     * @return 归还记录
     */
    List<AssetInfoReturnRecordResp> selectReturnRecord(@Param("assetId") Long assetId,
                                                       @Param("orgId") Long orgId);

    /**
     * 处置记录页签（按资产反查已审批处置明细；原值/净值/残值是制单时点快照，不随档案财务信息后续变动刷新）
     *
     * @param assetId 档案id
     * @param orgId   档案所属组织
     * @return 处置记录
     */
    List<AssetInfoDisposeRecordResp> selectDisposeRecord(@Param("assetId") Long assetId,
                                                         @Param("orgId") Long orgId);

    /**
     * 全景图/单据跳转的数据范围校验（只判组织，分类授权由 AssetInfoPermissionQueryService 补判）
     * <p>
     * 档案不走角色数据权限，框架传入的 userIdsPermission 不参与本查询。
     *
     * @param reqVo 权限校验条件（orderId、orgId）
     * @return 是否有查看权限
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo reqVo);

    /**
     * 按主键与组织物理删除资产档案，避免跨组织误删。
     *
     * @param ids   档案id集合
     * @param orgId 组织id
     * @return 删除条数
     */
    int physicalDeleteByIdsAndOrg(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);
}
