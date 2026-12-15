package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsTransferInProductDetailMapper;
import com.huake.erp.wms.entity.WmsTransferInProductDetail;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 库存调拨入库单产品仓位数量详情表(WmsTransferInProductDetail)表服务实现类
 *
 * @author sunxk
 * @since 2023-05-26
 */
@Slf4j
@Service
public class WmsTransferInProductDetailService extends
        ServiceImpl<WmsTransferInProductDetailMapper, WmsTransferInProductDetail> {

    @Resource
    private WmsTransferInProductDetailMapper wmsTransferInProductDetailMapper;


    /**
     * 通过ID查询单条数据
     *
     * @param inOrderId 库存调拨入库单id
     * @return 实例对象
     */
    public List<WmsTransferInProductDetail> queryPrdDetailByInOrderId(Long inOrderId) {
        LambdaQueryWrapper<WmsTransferInProductDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WmsTransferInProductDetail::getOrderId, inOrderId);
        return wmsTransferInProductDetailMapper.selectList(queryWrapper);
    }

    /**
     * 删除调拨入库单关联产品信息
     *
     * @param inOrderId 库存调拨入库单id
     * @param skuPdId   产品skuId
     */
    public void deletePrdDetailByInOrderId(Long inOrderId, Long skuPdId) {
        LambdaQueryWrapper<WmsTransferInProductDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WmsTransferInProductDetail::getOrderId, inOrderId);
        queryWrapper.eq(WmsTransferInProductDetail::getSkuPdId, skuPdId);
        wmsTransferInProductDetailMapper.delete(queryWrapper);
    }

    /**
     * 删除指定调拨出库货源明细的目的仓落位。
     *
     * @param inOrderId 调拨入库单 ID
     * @param sourceTransferDetailId 调拨出库货源明细 ID
     */
    public void deleteBySourceTransferDetailId(Long inOrderId, Long sourceTransferDetailId) {
        LambdaQueryWrapper<WmsTransferInProductDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WmsTransferInProductDetail::getOrderId, inOrderId);
        queryWrapper.eq(WmsTransferInProductDetail::getSourceTransferDetailId, sourceTransferDetailId);
        wmsTransferInProductDetailMapper.delete(queryWrapper);
    }


    /**
     * 库存调拨入库单产品仓库仓位出库数量设置
     *
     * @param orderId 库存调拨出库单id
     * @param skuPdId 产品id
     * @return #{@link WmsTransferOutProductDetail}
     */
    public List<WmsTransferInProductDetail> getInProductDetails(Long orderId, Long skuPdId) {
        return baseMapper.getInProductDetails(orderId, skuPdId);
    }

    /**
     * 查询指定调拨出库货源明细对应的入库落位。
     *
     * @param orderId 入库单 ID
     * @param sourceTransferDetailId 调拨出库货源明细 ID
     * @return 入库落位明细
     */
    public List<WmsTransferInProductDetail> getInProductDetailsBySourceDetailId(
            Long orderId, Long sourceTransferDetailId) {
        LambdaQueryWrapper<WmsTransferInProductDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(WmsTransferInProductDetail::getOrderId, orderId);
        queryWrapper.eq(WmsTransferInProductDetail::getSourceTransferDetailId, sourceTransferDetailId);
        return wmsTransferInProductDetailMapper.selectList(queryWrapper);
    }


}

