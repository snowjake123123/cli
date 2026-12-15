package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsTransferOutProductDetailMapper;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 调拨出库单产品仓位数量详情表(WmsTransferOutProductDetail)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-25
 */
@Service
public class WmsTransferOutProductDetailService extends ServiceImpl<WmsTransferOutProductDetailMapper, WmsTransferOutProductDetail> {

    /**
     * 查询调拨出库货源明细。
     *
     * @param detailId 货源明细 ID
     * @return 货源明细
     */
    public WmsTransferOutProductDetail getTransferOutProductDetail(Long detailId) {
        return baseMapper.queryById(detailId);
    }


    /**
     * 库存调拨出库单产品仓库仓位出库数量设置
     *
     * @param orderId 库存调拨出库单id
     * @return #{@link WmsTransferOutProductDetail}
     */
    public List<WmsTransferOutProductDetail> getOutProductDetailsByOrderId(Long orderId) {
        LambdaQueryWrapper<WmsTransferOutProductDetail> queryWrap = new LambdaQueryWrapper<>();
        queryWrap.eq(WmsTransferOutProductDetail::getOrderId, orderId);
        return baseMapper.selectList(queryWrap);
    }


    /**
     * 库存调拨出库单产品仓库仓位出库数量设置
     *
     * @param orderId 库存调拨出库单id
     * @param skuPdId 产品skuId
     * @return #{@link WmsTransferOutProductDetail}
     */
    public List<WmsTransferOutProductDetail> getOutProductDetails(Long orderId, Long skuPdId) {
        LambdaQueryWrapper<WmsTransferOutProductDetail> queryWrap = new LambdaQueryWrapper<>();
        queryWrap.eq(WmsTransferOutProductDetail::getOrderId, orderId);
        queryWrap.eq(WmsTransferOutProductDetail::getSkuPdId, skuPdId);
        return baseMapper.selectList(queryWrap);
    }


    /**
     * 删除调拨出库单产品仓位设置信息
     *
     * @param orderId 调拨出库单id
     */
    public void deleteByOrderIdAndSkuPdId(Long orderId, Long skuPdId) {
        LambdaQueryWrapper<WmsTransferOutProductDetail> queryWrap = new LambdaQueryWrapper<>();
        queryWrap.eq(WmsTransferOutProductDetail::getOrderId, orderId);
        queryWrap.eq(WmsTransferOutProductDetail::getSkuPdId, skuPdId);
        baseMapper.delete(queryWrap);
    }


}

