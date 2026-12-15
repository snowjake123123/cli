package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsApplyBillRelationExpenseMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.vo.resp.FmsApplyBillRelationExpenseListVo;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 付款/退款申请单关联订单费用信息业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-16
 */
@Service
public class FmsApplyBillRelationExpenseService extends ServiceImpl<FmsApplyBillRelationExpenseMapper,
        FmsApplyBillRelationExpense> {

    /**
     * 根据关联订单id查询相关费用详情
     *
     * @param id 关联订单id
     * @return 费用详情集合
     */
    public BaseResult<List<FmsApplyBillRelationExpenseListVo>> findRelationExpenseList(Long id) {
        List<FmsApplyBillRelationExpenseListVo> relationExpenseList =
                baseMapper.findRelationExpenseList(id, SecurityUtil.getUser().getOrgId());
        return BaseResult.ofSuccess(relationExpenseList);
    }

    /**
     * 根据申请单id物理删除关联费用信息
     *
     * @param ids 付款/退款申请单id
     */
    public void deleteBatch(List<Long> ids) {
        baseMapper.deleteByApplyIds(ids, SecurityUtil.getUser().getOrgId());
    }
}
