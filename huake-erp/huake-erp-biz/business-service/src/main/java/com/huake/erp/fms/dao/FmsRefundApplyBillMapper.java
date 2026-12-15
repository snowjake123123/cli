package com.huake.erp.fms.dao;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.BizRefundApplyInfosForSaleProfitDTO;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.vo.req.FmsRefundApplyBillBaseReqVo;
import com.huake.erp.fms.vo.resp.CurrentMonthRefundApplyVo;
import com.huake.erp.fms.vo.resp.FmsRefundApplyBillBasePageVo;
import com.huake.erp.fms.vo.resp.FmsRefundRecordRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 退款申请单持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-29
 */
@Mapper
public interface FmsRefundApplyBillMapper extends BaseMapper<FmsRefundApplyBillBase> {

    /**
     * 列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 退款申请单列表
     */
    @DataScope(tableAlias = "frabb", tableColumn = "create_by")
    Page<FmsRefundApplyBillBasePageVo> listRefundApplyBill(Page<FmsRefundApplyBillBasePageVo> page,
                                                           @Param("reqVo") FmsRefundApplyBillBaseReqVo reqVo);

    /**
     * 退款记录
     *
     * @param page    分页模型
     * @param orgId   组织id
     * @param ids     源单id
     * @param keyword 关键字
     * @return 退款记录列表
     */
    Page<FmsRefundRecordRespVo> listRefundRecord(Page<FmsRefundRecordRespVo> page,
                                                 @Param("orgId") Long orgId,
                                                 @Param("ids") List<Long> ids,
                                                 @Param("keyword") String keyword);

    List<FmsRefundRecordRespVo> listRefundRecord(@Param("orgId") Long orgId,
                                                 @Param("ids") List<Long> ids,
                                                 @Param("keyword") String keyword);

    /**
     * 当月外销退款记录
     *
     * @param orgId        组织id
     * @param beginOfMonth 当前月份开始日期
     * @return 当前月退款集合实体类
     */
    List<CurrentMonthRefundApplyVo> exportCurrentMonthRefundApplyList(
            @Param("orgId") Long orgId, @Param("dateTime") DateTime beginOfMonth);

    /**
     * 当月内销退款记录
     *
     * @param orgId        组织id
     * @param beginOfMonth 当前月份开始日期
     * @return 当前月退款集合实体类
     */
    List<CurrentMonthRefundApplyVo> domesticCurrentMonthRefundApplyList(
            @Param("orgId") Long orgId, @Param("dateTime") DateTime beginOfMonth);

    void clearSubmitDate(@Param("orderId") Long formId);

    List<BizRefundApplyInfosForSaleProfitDTO> selectRefundApplyInfosBySaleId(@Param("saleIds") List<Long> saleIds);

    /**
     * 查询是否权限
     *
     * @param permissionVo 查询参数
     * @return 是否有权限
     */
    @DataScope(tableAlias = "frabb", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
