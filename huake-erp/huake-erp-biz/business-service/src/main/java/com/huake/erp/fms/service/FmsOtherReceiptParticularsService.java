package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOtherReceiptParticularsMapper;
import com.huake.erp.fms.entity.FmsOtherReceiptParticulars;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptParticularsRespVo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-25
 */
@Service
public class FmsOtherReceiptParticularsService extends ServiceImpl<FmsOtherReceiptParticularsMapper, FmsOtherReceiptParticulars> {

    public List<FmsOtherReceiptParticularsRespVo> getParticularsForListByReceiptId(Long id) {
        return baseMapper.getParticularsForListByReceiptId(id);
    }

    public List<FmsOtherReceiptParticulars> getParticularsByReceiptId(Long id) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOtherReceiptParticulars.class)
                .eq(FmsOtherReceiptParticulars::getReceiptBaseId, id));
    }

    /**
     * 锁定读某张收款单的明细，只给「提交前先要知道关联源单才能上分布式锁」这一步用。
     * 这里不能用普通读：普通读会把事务的一致性读快照在这一刻建立，加锁之后的普通读就都读不到
     * 期间别的请求刚提交的单据；锁定读不参与快照，读到的就是当前值
     *
     * @param id 收款单id
     * @return 收款明细
     */
    public List<FmsOtherReceiptParticulars> listByReceiptIdForUpdate(Long id) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(FmsOtherReceiptParticulars.class)
                .eq(FmsOtherReceiptParticulars::getReceiptBaseId, id)
                .last("FOR UPDATE"));
    }
}
