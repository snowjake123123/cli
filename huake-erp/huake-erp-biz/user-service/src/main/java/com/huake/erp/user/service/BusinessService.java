package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.user.dao.BusinessMapper;
import com.huake.erp.user.enums.SysDeptQuoteEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 业务服务
 *
 * @author heyangyang
 * @since 2023-07-12
 */
@Service
@Slf4j
public class BusinessService {

    @Resource
    private BusinessMapper businessMapper;

    /**
     * 通用查询
     *
     * @param salesQuotation 查询数据的枚举
     * @param deptIds        部门id集合
     * @return 被部门引用的数量
     */
    public Integer countQuote(SysDeptQuoteEnum salesQuotation, List<Long> deptIds) {
        if (CollUtil.isEmpty(deptIds)) {
            return NumberConstants.ZERO;
        }
        return businessMapper.countQuote(salesQuotation, deptIds);
    }

    /**
     * 查询报销单引用部门的数量
     *
     * @param deptIds 部门集合
     * @return 查询报销单引用部门的数量
     */
    public Integer countQuoteReimbursement(List<Long> deptIds) {
        if (CollUtil.isEmpty(deptIds)) {
            return NumberConstants.ZERO;
        }
        return businessMapper.countQuoteReimbursement(deptIds);
    }

    /**
     * 付款单被引用的数量
     *
     * @param deptIds 部门id集合
     * @return 付款单被引用的数量
     */
    public Integer countPaymentOrder(List<Long> deptIds) {
        if (CollUtil.isEmpty(deptIds)) {
            return NumberConstants.ZERO;
        }
        return businessMapper.countPaymentOrder(deptIds);
    }
}
