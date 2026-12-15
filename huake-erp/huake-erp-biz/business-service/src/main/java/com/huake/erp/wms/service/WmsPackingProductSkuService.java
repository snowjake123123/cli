package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsPackingProductSkuMapper;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-09-10
 */

@Service
public class WmsPackingProductSkuService extends ServiceImpl<WmsPackingProductSkuMapper, WmsPackingProductSkuInfo> {

    public List<WmsPackingProductSkuInfo> getSukInfosByPackingProductIds(List<Long> packingProductIds) {
        return baseMapper.getSukInfosByPackingProductIds(packingProductIds);
    }

    public void deleteSkuInfoByPackingProductIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<>(WmsPackingProductSkuInfo.class).in(WmsPackingProductSkuInfo::getPackingProductId, ids));
    }
}
