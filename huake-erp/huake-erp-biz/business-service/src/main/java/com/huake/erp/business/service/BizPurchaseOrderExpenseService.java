package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderExpenseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderExpense;
import com.huake.erp.model.system.entity.SysAuxiliary;
import com.huake.erp.system.service.SysAuxiliaryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;

/**
 * 采购订单相关费用信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Service
public class BizPurchaseOrderExpenseService extends ServiceImpl<BizPurchaseOrderExpenseMapper,
        BizPurchaseOrderExpense> {


    @Resource
    private SysAuxiliaryService baseAuxiliaryService;

    /**
     * 批量新增采购订单相关费用信息并获取费用信息合计
     *
     * @param id                  采购订单id
     * @param purchaseExpenseList 费用信息集合
     * @return 费用信息合计
     */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal insertBatch(long id, List<BizPurchaseOrderExpense> purchaseExpenseList) {
        BigDecimal total = BigDecimal.ZERO;
        if (CollUtil.isEmpty(purchaseExpenseList)) {
            return total;
        }
        for (BizPurchaseOrderExpense expense : purchaseExpenseList) {
            expense.setId(null);
            expense.setPurchaseId(id);
            if (ObjectUtil.isNotNull(expense.getAmount())) {
                total = total.add(expense.getAmount());
            }
        }
        saveBatch(purchaseExpenseList);
        return total;
    }

    /**
     * 根据采购订单id删除相关费用信息(物理删除)
     *
     * @param id 采购订单id
     */
    public void deleteByPurchaseId(Long id) {
        baseMapper.deleteByPurchaseId(id);
    }


    /**
     * 实时修改费用信息列表
     *
     * @param purchaseId 采购订单id
     */
    public void frozenData(Long purchaseId) {
        List<BizPurchaseOrderExpense> bizPurchaseOrderExpenses = baseMapper.selectList(
                new LambdaQueryWrapper<BizPurchaseOrderExpense>()
                        .eq(BizPurchaseOrderExpense::getPurchaseId, purchaseId));

        List<Long> expenseIds = bizPurchaseOrderExpenses.stream()
                .map(BizPurchaseOrderExpense::getExpenseId).toList();
        if (CollUtil.isEmpty(expenseIds)) {
            return;
        }
        List<SysAuxiliary> dataList = baseAuxiliaryService.selectListByIds(expenseIds);

        //更换费用名称
        for (BizPurchaseOrderExpense bizPurchaseOrderExpense : bizPurchaseOrderExpenses) {
            Long expenseId = bizPurchaseOrderExpense.getExpenseId();
            for (SysAuxiliary data : dataList) {
                if (data.getId().equals(expenseId)) {
                    bizPurchaseOrderExpense.setExpenseName(data.getCnName());
                }
            }
        }

    }
}
