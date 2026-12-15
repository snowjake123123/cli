package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.vo.req.BizProductionOrderPageReqVo;
import com.huake.erp.business.vo.resp.BizProductionInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizProductionOrderBaseDetailRespVo;
import com.huake.erp.business.vo.resp.BizProductionOrderBasePageVo;
import com.huake.erp.business.vo.resp.trace.BizProductionEntryTraceVo;
import com.huake.erp.file.vo.resp.FileFunnelVo;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.vo.req.WmsOutboundSaleSupplyInfoVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 生产任务单-基础信息(BizProductionOrderBase)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-04-04
 */
@Mapper
public interface BizProductionOrderBaseMapper extends BaseMapper<BizProductionOrderBase> {

    /**
     * 查询指定行数据
     *
     * @param reqVo 查询条件
     * @param page  分页对象
     * @return 对象列表
     */
    @AccessControl
    Page<BizProductionOrderBasePageVo> getBizProductionOrderList(@Param("reqVo") BizProductionOrderPageReqVo reqVo,
                                                                 Page<BizProductionOrderBase> page);

    @AccessControl
    List<BizProductionOrderBase> selectOrder(@Param("reqVo") BizProductionOrderPageReqVo reqVo);

    @AccessControl
    List<SysUserListVo> prepared(@Param("reqVo") BizProductionOrderPageReqVo reqVo);

    @AccessControl
    List<SysUserListVo> cooperation(@Param("reqVo") BizProductionOrderPageReqVo reqVo);

    @AccessControl
    List<SysUserListVo> creator(@Param("reqVo") BizProductionOrderPageReqVo reqVo);

    @AccessControl
    List<SysUserListVo> getSalePrepared(@Param("reqVo") BizProductionOrderPageReqVo reqVo);

    @AccessControl
    List<FileFunnelVo> saleType(@Param("reqVo") BizProductionOrderPageReqVo reqVo);

    @AccessControl
    List<Long> getDeptId(@Param("reqVo") BizProductionOrderPageReqVo reqVo);


    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    BizProductionOrderBaseDetailRespVo getBizProductionOrderBaseById(@Param("id") Long id, @Param("orgId") Long orgId);

    List<WmsOutboundSaleSupplyInfoVo> findProductionPdInfosBySaleIds(@Param("saleIds") List<Long> saleIds,
                                                                     @Param("pdIds") List<Long> pdIds);

    void clearSubmitDate(@Param("orderId") Long formId);

    List<BizProductionInfosForSaleProfitDTO> selectOrderAmountBySaleId(@Param("orderIds") List<Long> domestIdList);


    /**
     * 根据供货计划单查询对应生产任务单和入库单信息
     *
     * @param sourceOrderIds 来源单据 ID 集合
     * @return #{@link List<BizProductionEntryTraceVo>}
     */
    List<BizProductionEntryTraceVo> getProductionEntriesBySourceOrderIds(@Param("sourceOrderIds") List<Long> sourceOrderIds);

    /**
     * 按供货计划单统计生产任务单已入库数量：需求按供货计划单拆分后，
     * 不能用销售订单维度的已入库量抵扣单张供货计划的待冻结量，否则后拆出的
     * 供货计划入库时补占量会被前面的入库单抵扣成 0。
     *
     * @param supplyPlanId 供货计划单ID
     * @param skuIds       SKU ID集合
     * @return 各 SKU 已入库数量
     */
    List<BizProductionOrderProduct> queryEntryInCountBySupplyPlanId(@Param("supplyPlanId") Long supplyPlanId,
                                                                    @Param("skuIds") Set<Long> skuIds);

    /**
     * 根据BOM ID列表查询对应BOM信息
     *
     * @param orgId     组织id
     * @param bomIdList BOM ID列表
     * @return #{@link Integer}
     */
    Integer countByBomId(@Param("orgId") Long orgId, @Param("bomIdList") List<Long> bomIdList);

    /**
     * 全景图权限校验
     *
     * @param permissionVo 查询参数
     * @return true/false
     */
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    /**
     * 选择生产任务单
     *
     * @param page  分页参数
     * @param reqVO 查询参数
     * @return 分页数据
     */
    @AccessControl
    Page<FmsApplyBillSelectBillPageVO> choiceBill(@Param("page") Page<FmsApplyBillSelectBillPageVO> page, @Param("reqVo") FmsApplyBillSelectBillReqVO reqVO);
}
