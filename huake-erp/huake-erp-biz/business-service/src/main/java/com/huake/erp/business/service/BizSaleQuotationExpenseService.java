package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizSaleQuotationExpenseMapper;
import com.huake.erp.business.entity.BizSaleQuotationExpense;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 报价单费用信息服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Service
public class BizSaleQuotationExpenseService extends ServiceImpl<BizSaleQuotationExpenseMapper,
        BizSaleQuotationExpense> {

    /**
     * 批量添加报价单费用信息
     *
     * @param id                报价单id
     * @param quotationExpenses 费用信息集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(Long id, String currencyName, List<BizSaleQuotationExpense> quotationExpenses) {
        for (BizSaleQuotationExpense item : quotationExpenses) {
            item.setId(null);
            item.setCurrency(currencyName);
            item.setQuotationId(id);
        }
        saveBatch(quotationExpenses);
    }

    /**
     * 获取费用信息合计
     *
     * @param quotationExpenses 费用信息集合
     * @return 费用合计
     */
    public BigDecimal getTotalAmount(List<BizSaleQuotationExpense> quotationExpenses) {
        BigDecimal total = BigDecimal.ZERO;
        for (BizSaleQuotationExpense item : quotationExpenses) {
            if (ObjectUtil.isNotNull(item.getAmount())) {
                total = total.add(item.getAmount());
            }
        }
        return total;
    }

    /**
     * 根据报价单id的集合获取报价单费用信息
     *
     * @param ids 报价单id集合
     * @return 报价单费用信息集合
     */
    public BaseResult<List<BizSaleQuotationExpense>> findByQuotationIds(List<Long> ids) {
        return BaseResult.ofSuccess(getByQuotationIds(ids));
    }

    /**
     * 根据报价单id集合获取报价单费用信息
     *
     * @param quotationIdList 报价单id集合
     * @return 报价单费用信息
     */
    public List<BizSaleQuotationExpense> getByQuotationIds(List<Long> quotationIdList) {
        if (CollUtil.isEmpty(quotationIdList)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<BizSaleQuotationExpense> queryWrapper = new LambdaQueryWrapper<BizSaleQuotationExpense>()
                .in(BizSaleQuotationExpense::getQuotationId, quotationIdList);
        return list(queryWrapper);
    }
}
