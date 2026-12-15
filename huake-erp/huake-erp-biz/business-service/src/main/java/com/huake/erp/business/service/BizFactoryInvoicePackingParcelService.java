package com.huake.erp.business.service;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizFactoryInvoicePackingParcelMapper;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcel;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 工厂发货单包裹信息表(BizFactoryInvoicePackingParcel)实体类
 *
 * @author kimi
 * @since 2024-07-02
 **/
@Service
public class BizFactoryInvoicePackingParcelService extends ServiceImpl<BizFactoryInvoicePackingParcelMapper, BizFactoryInvoicePackingParcel> {

    public void deleteParcelsByGroupIds(List<Long> delParcelGroupIds) {
        baseMapper.delete(new LambdaQueryWrapper<BizFactoryInvoicePackingParcel>()
                .in(BizFactoryInvoicePackingParcel::getParcelGroupId, delParcelGroupIds));
    }

    public List<BizFactoryInvoicePackingParcel> getParcelsByGroupIds(List<Long> parcelGroupIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<BizFactoryInvoicePackingParcel>()
                .in(BizFactoryInvoicePackingParcel::getParcelGroupId, parcelGroupIds));
    }
}
