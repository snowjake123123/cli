package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSaleReturnProductSpuMapper;
import com.huake.erp.business.entity.BizSaleReturnProductSpu;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSkuRespVo;
import com.huake.erp.business.vo.resp.BizSaleReturnProductSpuRespVo;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 销售退货单-SPU产品行 Service
 *
 * @author lwk
 * @since 2026-06-10
 */
@Service("bizSaleReturnProductSpuService")
public class BizSaleReturnProductSpuService extends ServiceImpl<BizSaleReturnProductSpuMapper, BizSaleReturnProductSpu> {

    @Resource
    private BizSaleReturnProductSpuMapper spuMapper;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizSaleReturnProductSkuService bizSaleReturnProductSkuService;
    /**
     * 根据销售退货单ID获取SPU产品列表（含快照信息）
     */
    public List<BizSaleReturnProductSpuRespVo> getSpuDetailsByBillId(Long billId) {
        return spuMapper.getSpuDetailsByBillId(billId);
    }

    /**
     * 根据销售退货单ID分页查询SPU产品列表（含快照信息）
     */
    public Page<BizSaleReturnProductSpuRespVo> pageSpuDetailsByBillId(Long billId, Page<BizSaleReturnProductSpuRespVo> page) {
        Page<BizSaleReturnProductSpuRespVo> bizSaleReturnProductSpuRespVoPage = spuMapper.pageSpuDetailsByBillId(page, billId);
        setProductImg(bizSaleReturnProductSpuRespVoPage.getRecords());
        bizSaleReturnProductSpuRespVoPage.getRecords().forEach(spu -> {
            List<BizSaleReturnProductSkuRespVo> skuItemList = bizSaleReturnProductSkuService.getSkuDetailsBySpuId(spu.getId());
            spu.setSkuItemList(skuItemList);
            spu.setReturnsCount(skuItemList.stream().map(BizSaleReturnProductSkuRespVo::getReturnsCount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add));
        });
        return bizSaleReturnProductSpuRespVoPage;
    }

    /**
     * 根据销售退货单ID集合删除SPU产品行
     */
    public void deleteByBillIds(List<Long> billIds) {
        spuMapper.deleteByBillIds(billIds);
    }

    /**
     * 根据销售退货单ID删除SPU产品行
     */
    public void deleteByBillId(Long billId) {
        spuMapper.deleteByBillIds(List.of(billId));
    }

    /**
     * 设置商品信息
     *
     * @param records 出库检验单商品信息
     */
    public void setProductImg(List<BizSaleReturnProductSpuRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizSaleReturnProductSpuRespVo::getPdId, "pdMainPath");
    }
}
