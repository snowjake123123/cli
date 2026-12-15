package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import com.huake.erp.fms.vo.req.FmsLoanRepaymentRecordVo;
import com.huake.erp.fms.vo.resp.FmsExpenseToBorrowRespVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentInfoRespVo;
import com.huake.erp.fms.vo.resp.FmsRepaymentRecordRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 借款单还款记录表(FmsLoanRepaymentRecord)表数据库访问层
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Mapper
public interface FmsLoanRepaymentRecordMapper extends BaseMapper<FmsLoanRepaymentRecord> {

    /**
     * 查询借款单还款记录
     *
     * @param objId   还款id
     * @param objType 还款类型
     * @return 实例对象
     */
    FmsLoanRepaymentRecordVo queryLoanRepaymentRecord(@Param("objId") Long objId, @Param("objType") Integer objType);

    /**
     * 查询借款单还款记录列表
     *
     * @param objId   还款id
     * @param objType 还款类型
     * @return 实例对象列表
     */
    List<FmsLoanRepaymentRecordVo> queryLoanRepaymentRecordList(@Param("objId") Long objId, @Param("objType") Integer objType);


    /**
     * 查询借款单还款记录
     *
     * @param fmsLoanRepaymentRecord 查询条件
     * @return 对象列表
     */
    List<FmsLoanRepaymentRecord> getList(FmsLoanRepaymentRecord fmsLoanRepaymentRecord);

    /**
     * 根据还款单id查询还款单还款信息
     *
     * @param objId 还款单id
     * @return 还款记录集合
     */
    List<FmsRepaymentInfoRespVo> listRepaymentInfoByObjId(@Param("objId") Long objId);

    /**
     * 根据借款单id查询借款单还款记录
     *
     * @param id    借款单id
     * @param orgId 组织id
     * @return 借款单还款记录
     */
    List<FmsRepaymentRecordRespVo> listRepaymentRecordByLoanId(@Param("id") Long id, @Param("orgId") Long orgId);

    /**
     * 根据objId删除关联单据
     *
     * @param id 单据id
     */
    void deleteByObjId(@Param("id") Long id);

    List<FmsExpenseToBorrowRespVo> listBorrowMoneyBillByObjIds(@Param("objIds") List<Long> objIds,
                                                               @Param("objType") Integer objType,
                                                               @Param("orgId") Long orgId);
}

