package com.huake.erp.fms.dao;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.business.vo.resp.SaleUserAmountRespVo;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.vo.req.FmsCollectionClaimRelatePageVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.AccessControl;
import com.huake.erp.user.vo.req.SysUserDeptParamReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 收款认领单基础信息表(FmsCollectionClaim)表数据库访问层
 *
 * @author kimi
 * @since 2023-05-25
 */
@Mapper
public interface FmsCollectionClaimRelateMapper extends JhBaseMapper<FmsCollectionClaimRelate> {

    /**
     * 根据订单ID集统计结汇手续费人民币总金额
     *
     * @param orderIds
     * @return
     */
    BigDecimal totalForeignExchangeSettlementFeeRmb(@Param("orderIds") List<Long> orderIds);

    /**
     * 根据订单ID集获取数据
     *
     * @param orderIds
     * @return
     */
    List<FmsCollectionClaimRelate> listByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 根据订单ID集统计收汇手续费人民币总金额
     *
     * @param orderIds
     * @return
     */
    BigDecimal totalForeignExchangeCollectionFeeAmountRmb(@Param("orderIds") List<Long> orderIds);

    /**
     * 批量插入
     *
     * @param relates 实体集合
     * @return 是否成功
     */
    int insertBatch(@Param("relates") List<FmsCollectionClaimRelate> relates);

    /**
     * 根据收款认领单单据id删除
     *
     * @param orderIds 收款认领单id集合
     */
    void deleteByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 查询源单的历史收款认领数据
     *
     * @param sourceOrderIds 源单ids
     * @return 查询结果
     */
    List<FmsCollectionClaimRelate> getHistoricalClaimRecord(@Param("sourceOrderIds") Set<Long> sourceOrderIds);


    /**
     * 收款认领单关联订单分页查询
     *
     * @param page  分页对象
     * @param reqVo 查询参数
     * @return 查询结果
     */
    Page<FmsCollectionClaimRelate> pageRelate(@Param("page") Page<FmsCollectionClaimRelate> page,
                                              @Param("reqVo") FmsCollectionClaimRelatePageVo reqVo);

    @AccessControl
    List<FmsCollectionClaimRelate> selectByOrderIds(@Param("orderIds") List<Long> orderIds,
                                                    @Param("reqVo") PermissionParamVo permissionParamVo);

    int updateFreezeStatusBySaleId(@Param("saleId") Long saleOrderId,
                                   @Param("flag") int status);

    List<FmsCollectionClaimRelate> getRelateOrderBySaleId(@Param("saleId") Long saleOrderId);

    int updateCancelFlagBySaleId(@Param("saleId") Long saleOrderId);

    List<FmsCollectionClaimRelate> selectAllByOrderIds(@Param("orderIds") List<Long> orderIds);


    List<SaleQuotaInternalVo.DeptReceivedAmount> queryReceivedAmountGroupByDept(@Param("orgId") Long orgId,
                                                                                @Param("year") Integer year);

    List<SaleUserAmountRespVo> queryReceivedAmountGroupByDeptAndUser(@Param("orgId") Long orgId,
                                                                     @Param("beginOfYear") DateTime beginOfYear,
                                                                     @Param("endOfYear") DateTime endOfYear,
                                                                     @Param("userIds") List<Long> userIds,
                                                                     @Param("deptIds") List<Long> deptIds);

    List<SaleQuotaInternalVo.YearMonthReceivedAmount> queryReceivedAmountYears(@Param("orgId") Long orgId,
                                                                               @Param("years") List<Integer> years);

    List<SaleQuotaInternalVo.DeptReceivedAmount> queryReceivedAmountDepts(@Param("deptIds") List<Long> deptIds,
                                                                          @Param("year") Integer year);

    List<SaleQuotaInternalVo.DeptReceivedAmount> queryUserDeptReceivedAmount(@Param("year") Integer year,
                                                                             @Param("userList") List<SysUserDeptParamReqVo> userList);

    List<SaleQuotaInternalVo.DeptReceivedAmount> queryUserMonthReceivedAmount(@Param("year") Integer year,
                                                                              @Param("userIds") List<Long> userIds,
                                                                              @Param("deptIds") List<Long> deptIds,
                                                                              @Param("orgId") Long orgId,
                                                                              @Param("startTime") Date startTime,
                                                                              @Param("endTime") Date endTime);
}
