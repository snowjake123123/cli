package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.internal.model.InvoiceRevokeStateSnapshot;
import com.huake.erp.wms.vo.req.WmsInvoiceTodoListReq;
import com.huake.erp.wms.vo.resp.WmsSentProductInfoRespVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceDoneListVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceProductFactoryDirectVo;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceTodoListResp;
import com.huake.erp.wms.vo.resp.inv.WmsInvoiceTodoListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出运计划单-基础信息表(WmsInvoiceBase) 数据库访问层
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Mapper
public interface WmsInvoiceBaseMapper extends BaseMapper<WmsInvoiceBase> {

    /**
     * 查询销售出运状态：未完成单保留，执行中和已完成单只计本销售有正计划量的单据。
     *
     * @param saleId 销售订单 ID
     * @param orgId 当前业务组织
     * @return 参与销售出运状态计算的出运单及母单，不包含其他销售独占的执行批次
     */
    List<WmsInvoiceBase> querySalesShipmentInvoices(@Param("saleId") Long saleId, @Param("orgId") Long orgId);

    /**
     * 按ID查询
     *
     * @param idList ID list
     * @return entity list
     */
    List<WmsInvoiceBase> queryList(@Param("idList") List<Long> idList);

    /**
     * 查询未完成列表
     *
     * @param req  查询参数
     * @param page 分页参数
     * @return 列表数据
     */
    @DataScope(tableAlias = {"ib", "ib"}, tableColumn = {"create_by", "follower_id"})
    Page<WmsInvoiceTodoListResp> queryPage(@Param("req") WmsInvoiceTodoListReq req,
                                           Page<WmsInvoiceTodoListResp> page);

    /**
     * 查询详情
     *
     * @param id 发货单ID
     * @return WmsInvoiceBaseWithChild
     */
    WmsInvoiceBase queryDetail(Long id);

    /**
     * 更新单据状态
     *
     * @param req entity
     * @return count
     */
    int updateStatus(@Param("req") WmsInvoiceBase req);

    /**
     * 在旧单据状态不变时推进审批通过状态。
     *
     * @param invoiceIds 本次同步推进的根单、子单 ID
     * @param oldBillStatus 旧业务状态
     * @param oldFlowState 旧流程状态
     * @param billStatus 新业务状态
     * @param flowState 新流程状态
     * @param updateTime 更新时间
     * @return 更新行数
     */
    int updateApprovedStatusIfCurrent(@Param("invoiceIds") List<Long> invoiceIds,
                                      @Param("oldBillStatus") Integer oldBillStatus,
                                      @Param("oldFlowState") Integer oldFlowState,
                                      @Param("billStatus") Integer billStatus,
                                      @Param("flowState") Integer flowState,
                                      @Param("updateTime") Long updateTime);

    /**
     * 按每张单据登记时的旧状态一次性 CAS 回退出运计划单。
     *
     * @param snapshots 单据 ID 及登记时旧状态快照
     * @param billStatus 撤回后的业务状态
     * @param flowState 撤回后的流程状态
     * @return 实际更新行数
     */
    int updateRevokeStatuses(@Param("snapshots") List<InvoiceRevokeStateSnapshot> snapshots,
                             @Param("billStatus") Integer billStatus,
                             @Param("flowState") Integer flowState);

    /**
     * 查询出运计划单子单信息-未完成
     *
     * @param invoiceIds 发货单ids
     * @return 出运计划单子单信息
     */
    List<WmsInvoiceTodoListVo> getChildrenToDoList(@Param("invoiceIds") List<Long> invoiceIds);

    /**
     * 查询出运计划单子单信息-已完成
     *
     * @param invoiceIds 发货单ids
     * @return 出运计划单子单信息
     */
    List<WmsInvoiceDoneListVo> getChildrenDoneList(@Param("invoiceIds") List<Long> invoiceIds);

    List<WmsInvoiceTodoListResp> getInvoiceTransData(@Param("invoiceIds") List<Long> invoiceIds);

    List<Long> getInvoiceIds(@Param("orgId") Long orgId, @Param("haveTrans") Boolean haveTrans);


    /**
     * 出运计划单专用 根据出运计划单id查询对应产品的直发数量
     *
     * @param invoiceIds 出运计划单id集合
     * @return #{@value WmsInvoiceProductFactoryDirectVo}产品的直发数量
     */
    List<WmsInvoiceProductFactoryDirectVo> getFactoryDirectPd4Invoice(@Param("invoiceIds") List<Long> invoiceIds);

    /**
     * 物理删除
     *
     * @param invoiceIds 删除的出运计划单id集合
     */
    void physicalDelete(@Param("invoiceIds") List<Long> invoiceIds);

    /**
     * 跟单员列表
     *
     * @param req  查询参数
     * @param page 分页参数
     * @return 跟单员列表
     */
    @DataScope(tableAlias = {"ib", "ib"}, tableColumn = {"create_by", "follower_id"})
    Page<SysUser> follower(@Param("req") WmsInvoiceTodoListReq req, Page<SysUser> page);

    /**
     * 制单人列表
     *
     * @param req  查询参数
     * @param page 分页参数
     * @return 制单人列表
     */
    @DataScope(tableAlias = {"ib", "ib"}, tableColumn = {"create_by", "follower_id"})
    Page<SysUser> creator(@Param("req") WmsInvoiceTodoListReq req, Page<SysUser> page);

    /**
     * 根据销售订单查询已发送产品数量
     *
     * @param sourceOrderIdList 销售订单id集合
     * @param invoiceId         撤回的出运计划单id
     * @return 发送产品信息
     */
    List<WmsSentProductInfoRespVo> selectSentProductInfoBySourceOrderIdList(
            @Param("sourceOrderIdList") List<Long> sourceOrderIdList,
            @Param("invoiceId") Long invoiceId);

    @DataScope(tableAlias = {"ib", "ib"}, tableColumn = {"create_by", "follower_id"})
    boolean isPanoramaPermission(@Param("req") BizOrderPermissionVo permissionVo);
}
