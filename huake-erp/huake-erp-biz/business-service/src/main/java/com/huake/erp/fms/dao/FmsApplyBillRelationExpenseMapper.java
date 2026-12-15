package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.vo.resp.FmsApplyBillRelationExpenseListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 付款申请单关联订单费用信息持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-16
 */
@Mapper
public interface FmsApplyBillRelationExpenseMapper extends BaseMapper<FmsApplyBillRelationExpense> {

    /**
     * 根据关联订单id查询相关费用详情
     *
     * @param id    关联订单id
     * @param orgId 组织id
     * @return 费用详情集合
     */
    List<FmsApplyBillRelationExpenseListVo> findRelationExpenseList(@Param("id") Long id,
                                                                    @Param("orgId") Long orgId);

    /**
     * 根据申请单id物理删除关联费用信息
     *
     * @param ids   付款/退款申请单id
     * @param orgId 组织id
     * @return 是否成功
     */
    int deleteByApplyIds(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    void deleteByRelationBillIds(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);
}
