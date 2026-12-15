package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizAfterSalesOrderProductSpuMapper;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.BizAfterSalesOrderProductPageVo;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.req.BizAfterSalesSelectSkuProductReq;
import com.huake.erp.business.vo.req.BizAfterSalesSkuItemReq;
import com.huake.erp.business.vo.req.BizAfterSalesSpuItemReq;
import com.huake.erp.business.vo.resp.AfterSalesProductForSaleOrderRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSkuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSaleSpuProductSelectRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderListProductRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderProductSkuRespVo;
import com.huake.erp.business.vo.resp.BizAfterSalesOrderProductSpuRespVo;
import com.huake.erp.business.vo.resp.sale.SaleOrderProductVO;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.system.util.AmountUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 售后服务单- 产品SPU信息表
 *
 * @author jiangzc
 * @since 2026-06-08
 */
@Service("BizAfterSalesOrderProductSpuService")
public class BizAfterSalesOrderProductSpuService extends ServiceImpl<BizAfterSalesOrderProductSpuMapper, BizAfterSalesOrderProductSpu> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private BizAfterSalesOrderProductSkuService bizAfterSalesOrderProductSkuService;
    @Resource
    private BizProductSpuSnapshotService bizProductSpuSnapshotService;

    public void handleSpuAndSkuProducts(Long id, List<BizAfterSalesSpuItemReq> spuItemList, Long orgId, Long tenantId) {

        // 删除旧产品信息
        if (Objects.nonNull(id)) {

            bizAfterSalesOrderProductSkuService.remove(
                    new LambdaQueryWrapper<BizAfterSalesOrderProductSku>()
                            .eq(BizAfterSalesOrderProductSku::getBillId, id)
            );

            remove(
                    new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>()
                            .eq(BizAfterSalesOrderProductSpu::getBillId, id)
            );

            // 关联快照信息
            bizProductSpuSnapshotService.deleteByOrderIds(Collections.singletonList(id));

        }
        List<BizAfterSalesOrderProductSpu> spuList = new ArrayList<>();
        List<BizAfterSalesOrderProductSku> skuList = new ArrayList<>();
        List<BizProductSpuSnapshot> spuSnapshotList = new ArrayList<>();
        List<BizProductSkuSnapshot> skuSnapshotList = new ArrayList<>();

        // 构建 SPU
        for (BizAfterSalesSpuItemReq spuReq : spuItemList) {
            // ====================== 【核心】生成并保存 SPU 快照 ======================
            BizProductSpuSnapshot spuSnapshot = buildSpuSnapshot(spuReq, id, orgId, tenantId);
            spuSnapshotList.add(spuSnapshot);
            Long spuSnapshotId = spuSnapshot.getSpuSnapshotId();


            BizAfterSalesOrderProductSpu spu = new BizAfterSalesOrderProductSpu();
            long productSpuId = IdWorker.getId();
            spu.setId(productSpuId);
            spu.setBillId(id);
            spu.setSourceBillId(spuReq.getSourceBillId());
            spu.setSourceBillType(spuReq.getSourceBillType());
            spu.setSourceBillDate(spuReq.getSourceBillDate());
            spu.setSpuSnapshotId(spuSnapshotId);
            spu.setPdId(spuReq.getPdId());
            spu.setOrderNum(spuReq.getOrderNum());
            spu.setGiveawayCount(spuReq.getGiveawayCount());
            spu.setSentCount(spuReq.getSentCount());
            spu.setSource(spuReq.getSource());
            spu.setSort(spuReq.getSort());
            spu.setWarrantyDeadline(spuReq.getWarrantyDeadline());

            spu.setOrgId(orgId);
            spu.setTenantId(tenantId);

            spuList.add(spu);


            // 构建SKU
            for (BizAfterSalesSkuItemReq skuReq : spuReq.getSkuItemList()) {
                BizProductSkuSnapshot skuSnapshot = buildSkuSnapshot(skuReq, spuSnapshotId, orgId, tenantId);
                skuSnapshotList.add(skuSnapshot);
                Long skuSnapshotId = skuSnapshot.getSkuSnapshotId();

                BizAfterSalesOrderProductSku sku = new BizAfterSalesOrderProductSku();
                sku.setBillId(id);
                sku.setSkuSnapshotId(skuSnapshotId);
                sku.setBillProductSpuId(productSpuId);
                sku.setSkuPdId(skuReq.getSkuPdId());
                sku.setOutSendNum(skuReq.getOutSendNum());
                sku.setWaitReceiveAmount(skuReq.getWaitReceiveAmount());
                sku.setAfterSalesTypeId(skuReq.getAfterSalesTypeId());
                sku.setAfterSalesType(skuReq.getAfterSalesType());
                sku.setAfterSalesCode(skuReq.getAfterSalesCode());
                sku.setAfterSalesReasonId(skuReq.getAfterSalesReasonId());
                sku.setAfterSalesReason(skuReq.getAfterSalesReason());
                sku.setReturnQuantity(skuReq.getReturnQuantity());
                sku.setReissueQuantity(skuReq.getReissueQuantity());
                sku.setSort(sku.getSort());
                sku.setOrgId(orgId);
                sku.setTenantId(tenantId);
                skuList.add(sku);
            }
        }

        // 批量保存SPU
        saveBatch(spuList);

        // 批量保存SKU
        bizAfterSalesOrderProductSkuService.saveBatch(skuList);

        // 批量保存kpu快照
        bizProductSpuSnapshotService.generateSnapshotWithSpu(spuSnapshotList, id, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());

        // 批量保存SKU快照
        bizProductSpuSnapshotService.generateSnapshotWithSku(skuSnapshotList);

    }

    private BizProductSpuSnapshot buildSpuSnapshot(BizAfterSalesSpuItemReq spuReq, Long id, Long orgId, Long tenantId) {
        BizProductSpuSnapshot snapshot = new BizProductSpuSnapshot();
        snapshot.setSpuSnapshotId(IdWorker.getId());
        snapshot.setSnapshotOrderId(id);
        snapshot.setSnapshotOrderType(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        snapshot.setPdId(spuReq.getPdId());
        snapshot.setPdCode(spuReq.getPdCode());
        snapshot.setPdCnName(spuReq.getPdCnName());
        snapshot.setPdCnModel(spuReq.getPdCnModel());
        snapshot.setSpecsCnName(spuReq.getSpecsCnName());
        snapshot.setMeterUnitName(spuReq.getMeterUnitName());
        snapshot.setMeterUnitEnName(spuReq.getMeterUnitEnName());
        snapshot.setMeterUnitSymbol(spuReq.getMeterUnitSymbol());
        snapshot.setSellByDate(spuReq.getSellByDate());
        snapshot.setCreateTime(new Date());
        snapshot.setOrgId(orgId);
        snapshot.setTenantId(tenantId);
        return snapshot;
    }

    private BizProductSkuSnapshot buildSkuSnapshot(BizAfterSalesSkuItemReq skuReq, Long spuSnapshotId, Long orgId, Long tenantId) {
        BizProductSkuSnapshot snapshot = new BizProductSkuSnapshot();
        snapshot.setSkuSnapshotId(IdWorker.getId());
        snapshot.setSpuSnapshotId(spuSnapshotId);
        snapshot.setSkuPdId(skuReq.getSkuPdId());
        snapshot.setSkuPdCode(skuReq.getSkuPdCode());
        snapshot.setSupplierId(skuReq.getSupplierId());
        snapshot.setSupplierCode(skuReq.getSupplierCode());
        snapshot.setSupplierName(skuReq.getSupplierName());
        snapshot.setSupplierType(skuReq.getSupplierType());
        snapshot.setSupplyGrade(skuReq.getSupplyGrade());
        snapshot.setReplenishSpecs(skuReq.getReplenishSpecs());
        snapshot.setManufacturerNo(skuReq.getManufacturerNo());
        snapshot.setProductionCycle(skuReq.getProductionCycle());
        snapshot.setOrgId(orgId);
        snapshot.setTenantId(tenantId);
        return snapshot;
    }


    /**
     * 选择售后服务单的产品信息-分页查询
     *
     * @param req 查询参数
     * @return 产品信息
     */
    public BaseResult<Page<BizAfterSaleSpuProductSelectRespVo>> saleProductPageForSelect(BizAfterSalesSelectProductReq req,
                                                                                         List<Long> completeSupplyPlanIds) {
        Page<BizAfterSaleSpuProductSelectRespVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        // 根据供应计划ID查询对应的产品信息
        Page<BizAfterSaleSpuProductSelectRespVo> rs = baseMapper.pageAfterSaleProductForSelect(completeSupplyPlanIds, req.getKeyword(), page);
        List<BizAfterSaleSpuProductSelectRespVo> records = rs.getRecords();
        if (records.isEmpty()) {
            return BaseResult.ofSuccess(rs);
        }
        // 填充相关销售订单信息（订单数量及赠品数量，质保截止日期）
        // 获取当前销售订单的所有产品信息
        List<SaleOrderProductVO> saleOrderProduct = baseMapper.selectSaleOrderProducts(req);
        Map<Long, SaleOrderProductVO> pdMap = saleOrderProduct.stream().collect(Collectors.toMap(SaleOrderProductVO::getPdId, saleOrderProductVO -> saleOrderProductVO));
        records.forEach(pd -> {
            SaleOrderProductVO saleOrderProductVO = pdMap.get(pd.getPdId());
            if (saleOrderProductVO != null) {
                pd.setOrderNum(AmountUtil.add(saleOrderProductVO.getOrderNum(), saleOrderProductVO.getGiveawayCount()));
                pd.setGiveawayCount(saleOrderProductVO.getGiveawayCount());
                pd.setSourceBillId(req.getSaleId());
                pd.setSourceBillType(req.getSaleType());
                pd.setSourceBillDate(saleOrderProductVO.getSourceBillDate());
                if (Objects.nonNull(pd.getSellByDate()) && Objects.nonNull(pd.getSourceBillDate())) {
                    pd.setWarrantyDeadline(DateUtil.offsetDay(pd.getSourceBillDate(), pd.getSellByDate()));
                }
                pd.setSource(1);
            }
        });
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizAfterSaleSpuProductSelectRespVo::getPdId, "pdMainPath");
        rs.setRecords(records);
        return BaseResult.ofSuccess(rs);
    }

    public List<BizAfterSaleSkuProductSelectRespVo> saleProductSkuPageForSelect(BizAfterSalesSelectSkuProductReq req, List<Long> supplyPlanIds) {
        return baseMapper.saleProductSkuPageForSelect(req, supplyPlanIds);
    }

    public List<BizAfterSalesOrderProductSpuRespVo> getDetailProducts(Long id) {
        // 获取spu信息
        List<BizAfterSalesOrderProductSpuRespVo> orderProductSpus = baseMapper.getSpuDetailsByBillId(id);

        List<Long> pdIds = orderProductSpus.stream().map(BizAfterSalesOrderProductSpuRespVo::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        // 获取sku信息
        List<BizAfterSalesOrderProductSkuRespVo> skuProducts = bizAfterSalesOrderProductSkuService.getSkuDetailsByBillId(id);
        Map<Long, List<BizAfterSalesOrderProductSkuRespVo>> spuMap = skuProducts.stream().collect(Collectors.groupingBy(BizAfterSalesOrderProductSkuRespVo::getBillProductSpuId));

        for (BizAfterSalesOrderProductSpuRespVo productSpu : orderProductSpus) {
            productSpu.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(productSpu.getPdId(), StringUtils.EMPTY));

            List<BizAfterSalesOrderProductSkuRespVo> productSkus = spuMap.get(productSpu.getId());
            productSpu.setSkuItemList(productSkus);
        }

        // 组装返回数据
        return orderProductSpus;

    }

    public void deleteAllByBillIds(List<Long> idList) {
        // 删除快照信息
        bizProductSpuSnapshotService.deleteByOrderIds(idList);
        // 删除spu信息
        baseMapper.delete(new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>().in(BizAfterSalesOrderProductSpu::getBillId, idList));
        // 删除sku信息
        bizAfterSalesOrderProductSkuService.getBaseMapper().delete(new LambdaQueryWrapper<BizAfterSalesOrderProductSku>().in(BizAfterSalesOrderProductSku::getBillId, idList));

    }

    public BaseResult<Page<BizAfterSalesOrderListProductRespVo>> getProductPageForList(Long billId, PageVO pageVO) {
        // 1. 组装查询条件Vo
        BizAfterSalesOrderProductPageVo productPageVo = new BizAfterSalesOrderProductPageVo();
        BeanUtil.copyProperties(pageVO, productPageVo);
        productPageVo.setBillId(billId);

        // 2. 手动查询真实总数据量（包含一对多JOIN膨胀后的行数）
        Long total = baseMapper.countByBill(productPageVo);

        // 3. 分页查询数据
        Page<BizAfterSalesOrderListProductRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize(), false);
        Page<BizAfterSalesOrderListProductRespVo> productPage = baseMapper.pageByBill(page, productPageVo);

        // 4. 手动设置总数据量
        productPage.setTotal(total);

        // 5. 设置产品主图
        List<BizAfterSalesOrderListProductRespVo> records = productPage.getRecords();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizAfterSalesOrderListProductRespVo::getPdId, "pdMainPath");
        productPage.setRecords(records);
        return BaseResult.ofSuccess(productPage);
    }

    public List<BizAfterSalesOrderProductSkuRespVo> getSkuDetailsByBillId(Long id) {
        return bizAfterSalesOrderProductSkuService.getSkuDetailsByBillId(id);
    }

    public List<AfterSalesProductForSaleOrderRespVo> getProductsByOrderIds(List<Long> afterSalesOrderIds) {
        return baseMapper.getProductsByOrderIds(afterSalesOrderIds);
    }
}

