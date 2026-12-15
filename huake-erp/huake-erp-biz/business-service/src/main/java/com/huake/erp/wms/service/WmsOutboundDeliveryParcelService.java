package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsOutboundDeliveryParcelMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcel;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 包裹组与包裹关联表 服务实现类
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Service
public class WmsOutboundDeliveryParcelService extends ServiceImpl<WmsOutboundDeliveryParcelMapper, WmsOutboundDeliveryParcel>
        implements IService<WmsOutboundDeliveryParcel> {

    /**
     * 根据出库单id和出库单产品id查询出库单产品包裹组关联表
     *
     * @param billId           出库单id
     * @param packingProductId 产品id
     * @return 包裹组关联表集合
     */
    public List<WmsMobilePackingPdParcelsResp> getParcelsByBillProduct(Long billId, Long packingProductId) {
        if (Objects.isNull(billId) || Objects.isNull(packingProductId)) {
            return Lists.newArrayList();
        }

        return baseMapper.getParcelsByBillProduct(billId, packingProductId);
    }

    public void deleteByParcelGroupIds(List<Long> parcelGroupIds) {
        if (CollUtil.isNotEmpty(parcelGroupIds)) {
            baseMapper.delete(new LambdaQueryWrapper<WmsOutboundDeliveryParcel>().in(WmsOutboundDeliveryParcel::getParcelGroupId, parcelGroupIds));
        }
    }
}
