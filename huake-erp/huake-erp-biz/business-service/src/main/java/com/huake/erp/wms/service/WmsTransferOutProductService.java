package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsTransferOutProductMapper;
import com.huake.erp.wms.entity.WmsTransferOutProduct;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 库存调拨出库单产品信息表(WmsTransferOutProduct)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-24
 */
@Service
public class WmsTransferOutProductService extends ServiceImpl<WmsTransferOutProductMapper, WmsTransferOutProduct> {


    /**
     * 通过ID查询单条数据
     *
     * @param outOrderId 库存调拨出库单id
     * @return 实例对象
     */
    public List<WmsTransferOutProduct> queryOutProductByOutOrderId(Long outOrderId) {
        LambdaQueryWrapper<WmsTransferOutProduct> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WmsTransferOutProduct::getOrderId, outOrderId);
        return baseMapper.selectList(queryWrapper);
    }

}

