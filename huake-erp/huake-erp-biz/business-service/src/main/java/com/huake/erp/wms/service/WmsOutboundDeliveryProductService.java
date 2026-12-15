package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.DownListTypeVo;
import com.huake.erp.wms.dao.WmsOutboundDeliveryProductMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.vo.resp.WmsOutboundDeliverySkuSendNumRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 出库单产品信息 服务实现类
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Service
public class WmsOutboundDeliveryProductService extends ServiceImpl<WmsOutboundDeliveryProductMapper, WmsOutboundDeliveryProduct>
        implements IService<WmsOutboundDeliveryProduct> {

    @Resource
    private WmsOutboundDeliveryParcelGroupRelationService outboundDeliveryParcelGroupRelationService;
    @Resource
    private WmsOutboundDeliveryProductSkuService outboundDeliveryProductSkuService;


    /**
     * 根据billId查询出库单产品信息
     *
     * @param billId 出库单id
     * @return 出库单产品信息
     */
    public List<WmsOutboundDeliveryProduct> listByBillId(Long billId) {
        return listByBillIds(Lists.newArrayList(billId));
    }

    /**
     * 查询出库单产品信息
     *
     * @param billIds 出库单ids
     * @return 出库单产品信息
     */
    public List<WmsOutboundDeliveryProduct> listByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.listByBillIds(billIds);
    }

    public WmsOutboundDeliveryProduct selectByProductId(Long productId) {
        return baseMapper.selectByProductId(productId);
    }

    public List<DownListTypeVo> getSaleOrderIdsByOutboundDate(Date startTime, Date endTime, Long orgId) {
        return baseMapper.getSaleOrderIdsByOutboundDate(startTime, endTime, orgId);
    }

    public List<WmsOutboundDeliveryProduct> getOutboundProductsWithSaleOrderId(Long saleId, Integer saleType) {
        return baseMapper.selectList(new LambdaQueryWrapper<>(WmsOutboundDeliveryProduct.class)
                .eq(WmsOutboundDeliveryProduct::getSaleOrderId, saleId)
                .eq(WmsOutboundDeliveryProduct::getSaleOrderType, saleType));
    }

    public Map<Long, Map<Long, String>> getOutBoundSaleInfos(Long billId) {
        List<WmsOutboundDeliveryProduct> products = baseMapper.selectList(new LambdaQueryWrapper<>(WmsOutboundDeliveryProduct.class)
                .eq(WmsOutboundDeliveryProduct::getBillId, billId));
        return products.stream()
                // 过滤空值：制单人ID、销售订单ID不能为空
                .filter(p -> p.getSalePreparedBy() != null && p.getSaleOrderId() != null)

                // 1. 第一层分组：按 制单人ID 分组
                .collect(Collectors.groupingBy(
                        WmsOutboundDeliveryProduct::getSalePreparedBy,

                        // 2. 第二层收集：转成 Map<销售订单ID, 订单单号>，自动去重
                        Collectors.toMap(
                                WmsOutboundDeliveryProduct::getSaleOrderId,
                                WmsOutboundDeliveryProduct::getSaleOrderCode,
                                // 重复ID 保留旧值（去重关键）
                                (oldVal, newVal) -> oldVal
                        )
                ));
    }

    /**
     * 清理待删除出库单的产品明细及其从属数据。
     *
     * @param outboundIds 出库单 ID
     */
    public void deleteByOutboundIds(List<Long> outboundIds) {
        // 查询对应的产品信息
        List<WmsOutboundDeliveryProduct> wmsOutboundDeliveryProducts = baseMapper.selectList(new LambdaQueryWrapper<>(WmsOutboundDeliveryProduct.class)
                .in(WmsOutboundDeliveryProduct::getBillId, outboundIds));

        List<Long> outboundProductIds = wmsOutboundDeliveryProducts.stream().map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).toList();
        deleteByProductIds(outboundProductIds);
    }

    /**
     * 删除出库产品、SKU 和对应的包裹关联。
     *
     * @param outboundProductIds 已确认可删除的出库产品行 ID
     */
    public void deleteByProductIds(List<Long> outboundProductIds) {
        if (CollUtil.isEmpty(outboundProductIds)) {
            return;
        }
        outboundDeliveryParcelGroupRelationService.deleteByOutboundProductIds(outboundProductIds);
        outboundDeliveryProductSkuService.deleteByOutboundProductIds(outboundProductIds);
        if (baseMapper.deleteBatchIds(outboundProductIds) != outboundProductIds.size()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    public List<WmsOutboundDeliverySkuSendNumRespVo> getOutBoundSkuProductSendNum(List<Long> outBoundSheetIds, List<Long> skuPdIds) {
        return baseMapper.getOutBoundSkuProductSendNum(outBoundSheetIds, skuPdIds);
    }
}
