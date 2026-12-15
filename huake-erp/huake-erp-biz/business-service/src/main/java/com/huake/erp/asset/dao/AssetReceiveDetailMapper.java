package com.huake.erp.asset.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.asset.entity.AssetReceiveDetail;
import com.huake.erp.asset.vo.req.AssetReturnOrderPageVo;
import com.huake.erp.asset.vo.resp.AssetReturnableDetailResp;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 资产领用明细 Mapper 接口
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Mapper
public interface AssetReceiveDetailMapper extends JhBaseMapper<AssetReceiveDetail> {

    /**
     * 归还审核通过累加已归还数量：条件带 {@code returned_num + #{returnNum} <= receive_num} 守卫，
     * 返回 0 即「超未归还数量」，由调用方整单回滚，不在 Java 侧先查后算（并发归还两条都读到老值会双双通过）
     *
     * @param receiveDetailId 领用明细id
     * @param returnNum       本次归还数量
     * @param orgId           单据所属组织
     * @return 影响行数，1 成功 / 0 数量越界
     */
    int increaseReturnedNum(@Param("receiveDetailId") Long receiveDetailId,
                            @Param("returnNum") Integer returnNum,
                            @Param("orgId") Long orgId);

    /**
     * 归还单未关联领用单时，按资产找最近一张「审核通过且未归还完」的领用明细作为回写锚点
     * （{@code bill_date desc, id desc} 取第一条；找不到返回 null，回写时跳过 returned_num 累加）
     *
     * @param assetId 资产档案id
     * @param orgId   单据所属组织
     * @return 命中的领用明细，无则为 null
     */
    AssetReceiveDetail selectLatestReturnableByAsset(@Param("assetId") Long assetId, @Param("orgId") Long orgId);

    /**
     * 领用单下未归还完（{@code returned_num < receive_num}）的明细。
     * 归还单关联领用单口径靠它做两件事：落库时按资产回填 receive_detail_id、提交时判「资产是否真在这张单里未归还」
     *
     * @param receiveOrderId 领用单id
     * @param orgId          单据所属组织
     * @return 未归还明细
     */
    List<AssetReceiveDetail> selectUnreturnedByReceiveOrder(@Param("receiveOrderId") Long receiveOrderId,
                                                            @Param("orgId") Long orgId);

    /**
     * 归还单明细放大镜：指定领用单下未归还（{@code returned_num < receive_num}）的明细分页。
     * 入参用归还单的分页 VO：领用单id 是这一步的上下文，不是归还单列表的筛选条件，不塞进领用单 VO
     *
     * @param page  分页参数
     * @param reqVo 查询条件（orgId、receiveOrderId、keyword、userIdsPermission）
     * @return 分页数据
     */
    @AccessControl
    Page<AssetReturnableDetailResp> findReturnableAssetPage(@Param("page") Page<AssetReturnableDetailResp> page,
                                                            @Param("reqVo") AssetReturnOrderPageVo reqVo);
}
