package com.huake.erp.business.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSaleReturnProductSkuMapper;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSkuRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售退货单-SKU明细行 Service
 *
 * @author lwk
 * @since 2026-06-10
 */
@Service("bizSaleReturnProductSkuService")
public class BizSaleReturnProductSkuService extends ServiceImpl<BizSaleReturnProductSkuMapper, BizSaleReturnProductSku> {

    @Resource
    private BizSaleReturnProductSkuMapper skuMapper;

    /**
     * 根据销售退货单ID获取SKU明细列表
     */
    public List<BizSaleReturnProductSkuRespVo> getSkuDetailsByBillId(Long billId) {
        return skuMapper.getSkuDetailsByBillId(billId);
    }

    /**
     * 根据SPU产品行ID获取SKU明细列表
     */
    public List<BizSaleReturnProductSkuRespVo> getSkuDetailsBySpuId(Long spuId) {
        return skuMapper.getSkuDetailsBySpuId(spuId);
    }

    /**
     * 根据销售退货单ID集合删除SKU明细行
     */
    public void deleteByBillIds(List<Long> billIds) {
        skuMapper.deleteByBillIds(billIds);
    }

    /**
     * 根据销售退货单ID删除SKU明细行
     */
    public void deleteByBillId(Long billId) {
        skuMapper.deleteByBillIds(List.of(billId));
    }
}
