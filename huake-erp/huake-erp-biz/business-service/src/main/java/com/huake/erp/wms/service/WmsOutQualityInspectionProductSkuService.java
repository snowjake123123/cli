package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsOutQualityInspectionProductSkuMapper;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 出库检验单产品SKU表 服务实现类
 */
@Service
public class WmsOutQualityInspectionProductSkuService extends ServiceImpl<WmsOutQualityInspectionProductSkuMapper, WmsOutQualityInspectionProductSku> {

    /**
     * 删除出库检验单产品SKU信息
     *
     * @param productIds 产品id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeByInspectionProductIdList(List<Long> productIds) {
        if (CollUtil.isEmpty(productIds)) {
            return;
        }
        LambdaQueryWrapper<WmsOutQualityInspectionProductSku> queryWrapper = new LambdaQueryWrapper<WmsOutQualityInspectionProductSku>()
                .in(WmsOutQualityInspectionProductSku::getInspectionProductId, productIds);
        remove(queryWrapper);
    }
}
