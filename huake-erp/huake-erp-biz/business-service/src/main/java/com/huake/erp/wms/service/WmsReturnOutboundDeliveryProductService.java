package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.wms.dao.WmsReturnOutboundDeliveryProductMapper;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WmsReturnOutboundDeliveryProductService extends ServiceImpl<WmsReturnOutboundDeliveryProductMapper, WmsReturnOutboundDeliveryProduct> {

    /**
     * 新增退货出库单产品信息
     *
     * @param product 产品信息
     * @return 影响行数
     */
    public int insert(WmsReturnOutboundDeliveryProduct product) {
        return baseMapper.insert(product);
    }

    /**
     * 根据ID删除产品信息
     *
     * @param id 产品信息ID
     * @return 影响行数
     */
    public int deleteById(Long id) {
        return baseMapper.deleteById(id);
    }

    /**
     * 根据ID查询产品信息
     *
     * @param id 产品信息ID
     * @return 产品信息
     */
    public WmsReturnOutboundDeliveryProduct selectPdInfoById(Long id) {
        return baseMapper.selectPdInfoById(id);
    }

    /**
     * 根据billId查询出库单产品信息
     *
     * @param billId 出库单id
     * @return 出库单产品信息
     */
    public List<WmsReturnOutboundDeliveryProduct> listByBillId(Long billId) {
        return listByBillIds(Lists.newArrayList(billId));
    }

    /**
     * 查询出库单产品信息
     *
     * @param billIds 出库单ids
     * @return 出库单产品信息
     */
    public List<WmsReturnOutboundDeliveryProduct> listByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.listByBillIds(billIds);
    }

    public void updateProductsRemark(List<WmsReturnOutboundDeliveryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        baseMapper.updateProductsRemark(products);
    }

    /**
     * 回写退货出库产品成本。
     *
     * @param products 成本结果
     * @return 是否全部更新
     */
    public boolean updateCost(List<WmsReturnOutboundDeliveryProduct> products) {
        return !CollUtil.isEmpty(products) && baseMapper.updateCost(products) == products.size();
    }
}
