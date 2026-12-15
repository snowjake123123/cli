package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsForeignExchangeToBillRelateMapper;
import com.huake.erp.fms.entity.FmsForeignExchangeToBillRelate;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

/**
 * 外汇到账单服务类
 *
 * @author heyangyang
 * @since 2024-07-02
 */
@Service
@Slf4j
public class FmsForeignExchangeToBillRelateService extends ServiceImpl<FmsForeignExchangeToBillRelateMapper, FmsForeignExchangeToBillRelate> {


    /**
     * 查询全部关联订单信息
     *
     * @param orderIds 收款认领单单据主键集合
     * @return 查询结果
     */
    public List<FmsForeignExchangeToBillRelate> getAllRelateList(List<Long> orderIds) {
        List<FmsForeignExchangeToBillRelate> relateList = baseMapper.selectAllByIds(orderIds);
        if (CollUtil.isNotEmpty(relateList)) {
            relateList.forEach(r -> r.setSourceOrderTypeName(BizSourceBillTypeEnum.getDescByValue(r.getSourceOrderType())));
        }
        return relateList;
    }

    public List<FmsForeignExchangeToBillRelate> listByOrderIds(Set<Long> orderSet) {
        return baseMapper.listByOrderIds(orderSet);
    }
}
