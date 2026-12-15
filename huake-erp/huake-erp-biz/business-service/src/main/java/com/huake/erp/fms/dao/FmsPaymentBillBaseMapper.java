package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.vo.req.FmsPaymentBillReqVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillListVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillPageVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillUserInfoVo;
import com.huake.erp.fms.vo.resp.cancel.FmsPaymentBillMergeVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseReconciliationPaymentInfoRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 付款单持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Mapper
public interface FmsPaymentBillBaseMapper extends BaseMapper<FmsPaymentBillBase> {

    /**
     * 付款单列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 付款单列表
     */
    @DataScope(tableAlias = "fpbb", tableColumn = "create_by")
    Page<FmsPaymentBillListVo> listPaymentBill(Page<FmsPaymentBillListVo> page,
                                               @Param("reqVo") FmsPaymentBillReqVo reqVo);

    /**
     * 获取待付款制单人列表
     *
     * @param orgId 组织id
     * @return 制单人信息
     */
    List<FmsPaymentBillUserInfoVo> listObligationPrepareBy(@Param("orgId") Long orgId);

    /**
     * 获取单据所有申请人信息
     *
     * @param orgId 组织id
     * @return 申请人信息
     */
    List<FmsPaymentBillUserInfoVo> listObligationApplicant(@Param("orgId") Long orgId);

    List<FmsPaymentBillPageVo> querySubOrderByParentOrderIds(@Param("billIds") List<Long> orderIds);

    @DataScope(tableAlias = "fpbb", tableColumn = "create_by")
    List<String> funnelAccountName(@Param("orgId") Long orgId, @Param("paramVo") PermissionParamVo paramVo);

    @DataScope(tableAlias = "fpbb", tableColumn = "create_by")
    List<String> funnelPaymentAccountName(@Param("orgId") Long orgId,
                                          @Param("paramVo") PermissionParamVo permissionParamVo);

    void insertBatch(@Param("payments") List<FmsPaymentBillBase> payments);

    List<FmsPaymentBillMergeVo> getPaymentBillMergeVoBySourceBillId(@Param("billIds") List<Long> orderIds,
                                                                    @Param("includeBillStatusList") List<Integer> includeBillStatusList,
                                                                    @Param("excludeBillStatusList") List<Integer> excludeBillStatusList);

    List<PurchaseReconciliationPaymentInfoRespVo> listPaymentBillsByPurchaseOrderIds(@Param("orderIds") Set<Long> orderIds);

    /**
     * 根据付款单ID批量删除付款单（物理删除）
     *
     * @param paymentBillIds 付款单ID集合
     */
    void physicalDeleteByBillIds(@Param("paymentBillIds") List<Long> paymentBillIds, @Param("orgId") Long orgId);

    void physicalDelete(@Param("id") Long id);

    /**
     * 批量判断子单是否还可以红冲
     *
     * @param billIds 子单ID列表
     * @return Map<billId, isAllRedReverse> true表示还可以红冲
     */
    List<Map<String, Object>> canRedFlushByBillIds(@Param("billIds") List<Long> billIds);

    /**
     * 判断是否是全景权限
     *
     * @param permissionVo 权限参数
     * @return 是否是全景权限
     */
    @DataScope(tableAlias = "fpbb", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);

    /**
     * 查询付款申请单对应的付款日期
     *
     * @param sourceBillIdList 付款申请单id集合
     * @return 付款单信息
     */
    List<FmsPaymentBillBase> selectBySourceOrder(@Param("sourceBillIdList") List<Long> sourceBillIdList);
}
