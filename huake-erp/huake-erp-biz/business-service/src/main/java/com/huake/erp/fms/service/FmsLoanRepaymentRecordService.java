package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsLoanRepaymentRecordMapper;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import com.huake.erp.fms.vo.req.FmsLoanRepaymentRecordVo;
import com.huake.erp.fms.vo.resp.FmsExpenseToBorrowRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 借款单还款记录表(FmsLoanRepaymentRecord)表服务实现类
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Service
public class FmsLoanRepaymentRecordService extends ServiceImpl<FmsLoanRepaymentRecordMapper, FmsLoanRepaymentRecord> {

    @Resource
    private FmsLoanRepaymentRecordMapper expenseApplyLoanMapper;

    /**
     * 查询借款单还款记录(一次)
     *
     * @param objId 还款id
     * @return 实例对象
     */
    public FmsLoanRepaymentRecordVo queryLoanRepaymentRecords(Long objId) {
        return queryLoanRepaymentRecord(objId, null);
    }
    /**
     * 查询借款单还款记录
     *
     * @param objId 还款id
     * @return 实例对象
     */
    public FmsLoanRepaymentRecordVo queryLoanRepaymentRecord(Long objId) {
        return queryLoanRepaymentRecord(objId, null);
    }

    /**
     * 查询借款单还款记录
     *
     * @param objId   还款id
     * @param objType 还款类型
     * @return 实例对象
     */
    public FmsLoanRepaymentRecordVo queryLoanRepaymentRecord(Long objId, Integer objType) {
        return expenseApplyLoanMapper.queryLoanRepaymentRecord(objId, objType);
    }

    /**
     * 查询借款单还款记录列表
     *
     * @param objId 还款id
     * @return 实例对象列表
     */
    public List<FmsLoanRepaymentRecordVo> queryLoanRepaymentRecordList(Long objId) {
        return queryLoanRepaymentRecordList(objId, null);
    }

    /**
     * 查询借款单还款记录列表
     *
     * @param objId   还款id
     * @param objType 还款类型
     * @return 实例对象列表
     */
    public List<FmsLoanRepaymentRecordVo> queryLoanRepaymentRecordList(Long objId, Integer objType) {
        return expenseApplyLoanMapper.queryLoanRepaymentRecordList(objId, objType);
    }


    /**
     * 新增数据
     *
     * @param fmsLoanRepaymentRecord 实例对象
     * @return 实例对象
     */
    public FmsLoanRepaymentRecord insert(FmsLoanRepaymentRecord fmsLoanRepaymentRecord) {
        expenseApplyLoanMapper.insert(fmsLoanRepaymentRecord);
        return fmsLoanRepaymentRecord;
    }


    /**
     * 通过费用报销申请单id删除费用抵扣借款单明细
     *
     * @param applyId 费用报销单id
     */
    public void deleteExpenseApplyLoan(Long applyId) {
        LambdaQueryWrapper<FmsLoanRepaymentRecord> query = new LambdaQueryWrapper<>();
        query.eq(FmsLoanRepaymentRecord::getObjId, applyId);
        expenseApplyLoanMapper.delete(query);
    }

    /**
     * 通过费用报销申请单id查询费用抵扣借款单明细
     *
     * @param objIds  关联id
     * @param objType 关联类型
     * @param orgId   组织id
     * @return 费用抵扣借款单明细
     */
    public List<FmsExpenseToBorrowRespVo> listBorrowMoneyBillByObjIds(List<Long> objIds, Integer objType, Long orgId) {
        return expenseApplyLoanMapper.listBorrowMoneyBillByObjIds(objIds, objType, orgId);
    }

}

