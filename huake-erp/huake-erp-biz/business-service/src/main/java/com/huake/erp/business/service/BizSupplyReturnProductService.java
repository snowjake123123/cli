package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizSupplyReturnProductMapper;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnBatch;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.vo.req.BizProductionSelectProductReq;
import com.huake.erp.business.vo.req.BizPurchaseSelectProductReq;
import com.huake.erp.business.vo.req.BizSupplyReturnProductPageVo;
import com.huake.erp.business.vo.resp.BizProductionReturnProductListVo;
import com.huake.erp.business.vo.resp.BizPurchaseReturnProductListVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnAllocatedBatchVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 供应退货产品信息服务。
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Service("bizSupplyReturnProductService")
public class BizSupplyReturnProductService extends ServiceImpl<BizSupplyReturnProductMapper, BizSupplyReturnProduct> {


    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private BizSupplyReturnBatchService supplyReturnBatchService;

    /**
     * 查询单据的产品信息
     *
     * @param billId 单据ID
     * @return 产品信息
     */
    public List<BizSupplyReturnProduct> listByBill(Long billId) {
        List<BizSupplyReturnProduct> salesProducts = baseMapper.listByBillId(billId);
        attachBatchLists(salesProducts);
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(salesProducts, BizSupplyReturnProduct::getPdId, "pdMainPath");
        return salesProducts;
    }

    /**
     * 查询采购退货对应的本位币业务单价，生产退货由成本服务按原入库单取值。
     *
     * @param billId 供应退货单 ID
     * @return 退货产品行及采购本位币单价，生产退货单价为空
     */
    public List<BizSupplyReturnProduct> listBusinessUnitPrices(Long billId) {
        return baseMapper.listBusinessUnitPrices(billId);
    }

    public List<BizSupplyReturnProduct> listByBillIds(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return new ArrayList<>();
        }
        List<BizSupplyReturnProduct> products = baseMapper.listByBillIds(billIds);
        attachBatchLists(products);
        return products;
    }

    /**
     * 选择采购订单的产品信息-分页查询
     *
     * @param req 查询参数
     * @return 产品信息
     */
    public BaseResult<Page<BizPurchaseReturnProductListVo>> pagePurchaseProductForSelect(
            BizPurchaseSelectProductReq req) {
        Page<BizPurchaseReturnProductListVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<BizPurchaseReturnProductListVo> voPage = baseMapper.pagePurchaseProductForSelect(req, page);
        List<BizPurchaseReturnProductListVo> records = voPage.getRecords();
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizPurchaseReturnProductListVo::getPdId, "pdMainPath");
        voPage.setRecords(records);
        return BaseResult.ofSuccess(voPage);
    }

    /**
     * 选择生产订单的产品信息-分页查询
     *
     * @param req 查询参数
     * @return 产品信息
     */
    public BaseResult<Page<BizProductionReturnProductListVo>> pageProductionProductForSelect(
            BizProductionSelectProductReq req) {
        Page<BizProductionReturnProductListVo> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<BizProductionReturnProductListVo> voPage = baseMapper.pageProductionProductForSelect(req, page);
        // 设置产品主图
        List<BizProductionReturnProductListVo> records = voPage.getRecords();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizProductionReturnProductListVo::getPdId, "pdMainPath");
        voPage.setRecords(records);
        return BaseResult.ofSuccess(voPage);
    }

    /**
     * 分页查询单据的产品信息
     *
     * @param billId 单据ID
     * @param pageVO 分页参数
     * @return 产品信息
     */
    public BaseResult<Page<BizSupplyReturnProduct>> pageByBill(Long billId, PageVO pageVO) {
        Page<BizSupplyReturnProduct> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        BizSupplyReturnProductPageVo productPageVo = new BizSupplyReturnProductPageVo();
        BeanUtil.copyProperties(pageVO, productPageVo);
        productPageVo.setBillId(billId);
        Page<BizSupplyReturnProduct> productPage = baseMapper.pageByBill(page, productPageVo);
        // 设置产品主图
        List<BizSupplyReturnProduct> records = productPage.getRecords();
        attachBatchLists(records);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizSupplyReturnProduct::getPdId, "pdMainPath");
        productPage.setRecords(records);
        return BaseResult.ofSuccess(productPage);
    }

    /**
     * 查询采购退货单/生产退货单的产品信息 - 实时获取已退货数量
     *
     * @param billId          单据ID
     * @param billType        单据类型 42-采购退货单, 43-生产退货单
     * @param needNewestCount 是否需要最新数量
     * @return 结果
     */
    public List<BizSupplyReturnProduct> listByBillWithReturnedCount(Long billId, Integer billType,
                                                                    boolean needNewestCount) {
        return listByBillWithReturnedCount(billId, billType, needNewestCount, true);
    }

    /**
     * 查询采购退货单/生产退货单的产品信息，并按需挂载 ERP 批次草稿。
     *
     * @param billId                 单据 ID
     * @param billType               单据类型：42 采购退货单、43 生产退货单
     * @param needNewestCount        是否查询最新数量
     * @param attachPersistedBatches 是否挂载 ERP 持久化批次
     * @return 产品信息
     */
    public List<BizSupplyReturnProduct> listByBillWithReturnedCount(Long billId, Integer billType,
                                                                    boolean needNewestCount,
                                                                    boolean attachPersistedBatches) {
        List<BizSupplyReturnProduct> supplyReturnProducts = Lists.newArrayList();
        if (Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())) {
            supplyReturnProducts = baseMapper.listPurchaseByBillWithReturnedCount(billId, needNewestCount);
        } else if (Objects.equals(billType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            supplyReturnProducts = baseMapper.listProductionByBillWithReturnedCount(billId);
        }
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                supplyReturnProducts, BizSupplyReturnProduct::getPdId, "pdMainPath");
        if (attachPersistedBatches) {
            attachBatchLists(supplyReturnProducts);
        } else {
            initializeBatchLists(supplyReturnProducts);
        }
        return supplyReturnProducts;
    }

    /**
     * 将 WMS 实际有效分配挂载到供应退货产品行的三类批次列表。
     *
     * @param base        供应退货单
     * @param products    供应退货产品行
     * @param allocations WMS 实际有效分配
     */
    public void attachAllocatedBatchLists(BizSupplyReturn base, List<BizSupplyReturnProduct> products,
                                          List<BizSupplyReturnAllocatedBatchVo> allocations) {
        List<BizSupplyReturnBatch> batches = new ArrayList<>();
        Map<Long, BizSupplyReturnProduct> productById = products.stream()
                .collect(Collectors.toMap(BizSupplyReturnProduct::getId, Function.identity(), (left, right) -> left));
        for (BizSupplyReturnAllocatedBatchVo allocation : allocations) {
            BizSupplyReturnProduct product = productById.get(allocation.getProductId());
            if (product == null) {
                throw new ServiceException(BusinessCenterErrorCode.E39721, allocation.getProductId());
            }
            validateAllocatedProduct(product, allocation);
            batches.add(toAllocatedBatch(base, product, allocation));
        }
        attachBatchLists(products, batches);
    }

    /**
     * 删除单据的产品信息
     *
     * @param billIdList 单据ID集合
     */
    public void deleteAllByBill(List<Long> billIdList) {
        this.baseMapper.delete(new LambdaQueryWrapper<BizSupplyReturnProduct>()
                .in(BizSupplyReturnProduct::getBillId, billIdList));
    }

    /**
     * 保存单据的产品信息
     *
     * @param bill   单据ID
     * @param pdList 产品信息列表
     */
    public void saveForBill(Long bill, List<BizSupplyReturnProduct> pdList) {
        List<Long> pdIds = pdList.stream().map(BizSupplyReturnProduct::getId).toList();

        List<BizSupplyReturnProduct> exists = listByBill(bill);
        List<Long> existsIds = exists.stream().map(BizSupplyReturnProduct::getId).toList();
        // 需要删除的
        List<Long> deleteIds = (List<Long>) CollUtil.subtract(existsIds, pdIds);
        this.removeByIds(deleteIds);

        this.saveOrUpdateBatch(pdList);
    }

    /**
     * 通过spuid获取采购退货数量
     *
     * @param pdIds     产品id集合
     * @param startDate 开始时间
     * @param endDate   结束时间
     * @param orgId     组织id
     * @return {@link Map }<{@link Long }, {@link BigDecimal }>
     */
    public Map<Long, Map<String, Object>> getReturnedNumByPdIds(List<Long> pdIds, Date startDate, Date endDate, Long orgId) {
        return baseMapper.getReturnedNumByPdIds(pdIds, startDate, endDate, orgId);
    }

    /**
     * 通过skuIds获取采购退货数量
     *
     * @param skuIds    产品id集合
     * @param startDate 开始时间
     * @param endDate   结束时间
     * @param orgId     组织id
     * @return {@link Map }<{@link Long }, {@link BigDecimal }>
     */
    public Map<Long, Map<String, Object>> getReturnedNumBySkuIds(List<Long> skuIds, Date startDate, Date endDate, Long orgId) {
        return baseMapper.getReturnedNumBySkuIds(skuIds, startDate, endDate, orgId);
    }

    /**
     * 查询采购-退货单退货产品
     *
     * @param sourceOrderIds 单据id
     * @return 查询结果
     */
    public List<BizSupplyReturnProduct> getPurchaseReturns(List<Long> sourceOrderIds) {
        List<BizSupplyReturnProduct> products = baseMapper.getPurchaseReturns(sourceOrderIds);
        attachBatchLists(products);
        return products;
    }

    private void attachBatchLists(List<BizSupplyReturnProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> billIds = products.stream().map(BizSupplyReturnProduct::getBillId).distinct().toList();
        attachBatchLists(products, supplyReturnBatchService.listByBills(billIds));
    }

    private void attachBatchLists(List<BizSupplyReturnProduct> products, List<BizSupplyReturnBatch> batches) {
        initializeBatchLists(products);
        Map<Long, BizSupplyReturnProduct> productById = products.stream()
                .collect(Collectors.toMap(BizSupplyReturnProduct::getId, Function.identity(), (left, right) -> left));
        for (BizSupplyReturnBatch batch : batches) {
            BizSupplyReturnProduct product = productById.get(batch.getProductId());
            if (product == null) {
                continue;
            }
            if (Objects.equals(batch.getWarehouseType(), WarehouseTypeEnum.STANDARD.getValue())) {
                product.getNormBatchList().add(batch);
            } else if (Objects.equals(batch.getWarehouseType(), WarehouseTypeEnum.GIVEAWAYS.getValue())) {
                product.getGiftBatchList().add(batch);
            } else if (Objects.equals(batch.getWarehouseType(), WarehouseTypeEnum.DEFECTIVE.getValue())) {
                product.getInferiorBatchList().add(batch);
            }
        }
        // 退货数量由三组批次明细合计派生，供详情与产品列表回显；批次为空时保持 0
        products.forEach(product -> product.setReturnsCount(product.returnQuantity()));
    }

    private void initializeBatchLists(List<BizSupplyReturnProduct> products) {
        for (BizSupplyReturnProduct product : products) {
            product.setNormBatchList(new ArrayList<>());
            product.setGiftBatchList(new ArrayList<>());
            product.setInferiorBatchList(new ArrayList<>());
        }
    }

    private void validateAllocatedProduct(BizSupplyReturnProduct product,
                                          BizSupplyReturnAllocatedBatchVo allocation) {
        if (!Objects.equals(product.getPdId(), allocation.getPdId())
                || !Objects.equals(product.getSkuPdId(), allocation.getSkuPdId())) {
            throw new ServiceException(BusinessCenterErrorCode.E39727, allocation.getSystemBatchNo());
        }
    }

    private BizSupplyReturnBatch toAllocatedBatch(BizSupplyReturn base, BizSupplyReturnProduct product,
                                                  BizSupplyReturnAllocatedBatchVo allocation) {
        BizSupplyReturnBatch batch = new BizSupplyReturnBatch();
        batch.setBillId(base.getId());
        batch.setBillType(base.getBillType());
        batch.setProductId(product.getId());
        batch.setSourceOrderId(base.getSourceBillId());
        batch.setInboundBillType(allocation.getInboundBillType());
        batch.setInboundBillId(allocation.getInboundBillId());
        batch.setInboundBillCode(allocation.getInboundBillCode());
        batch.setInboundBillCreatorId(allocation.getInboundBillCreatorId());
        batch.setInboundBillProductId(allocation.getInboundBillProductId());
        batch.setSkuSnapshotId(product.getSkuSnapshotId());
        batch.setSkuPdId(allocation.getSkuPdId());
        batch.setPdId(allocation.getPdId());
        batch.setWarehouseType(allocation.getWarehouseType());
        batch.setSystemBatchNo(allocation.getSystemBatchNo());
        batch.setExternalBatchNo(allocation.getExternalBatchNo());
        // 退货数量 = 已完成出库数量 + 当前有效分配数量：完成出库的事实行有效分配为 0，仅看有效分配会丢已退空批次
        batch.setReturnQty(Objects.requireNonNullElse(allocation.getOutboundQty(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(allocation.getEffectiveAllocationQty(), BigDecimal.ZERO)));
        batch.setOrgId(base.getOrgId());
        batch.setTenantId(base.getTenantId());
        return batch;
    }


}

