package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.vo.resp.trace.BizInvoiceOutboundTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceVo;
import com.huake.erp.business.vo.resp.trace.BizProductOutboundTraceVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.system.util.NumberCompareUtil;
import com.huake.erp.wms.dao.WmsInvoiceProductMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.internal.model.WmsInvoiceShipmentSummary;
import com.huake.erp.wms.vo.search.WmsInvoiceProductSelVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 出运计划单-产品关联表(WmsInvoiceProduct) 服务实现类
 *
 * @author wangkai
 * @since 2023-05-11
 */
@Slf4j
@Service("wmsInvoiceProductService")
public class WmsInvoiceProductService extends ServiceImpl<WmsInvoiceProductMapper, WmsInvoiceProduct> {


    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private WmsInvoiceService wmsInvoiceService;
    @Resource
    private WmsInvoiceProductSkuService wmsInvoiceProductSkuService;

    /**
     * 查询产品信息
     *
     * @param invoiceIds 出运计划单ID
     * @return 产品信息
     */
    public List<WmsInvoiceProduct> queryByOrderIds(List<Long> invoiceIds) {
        List<WmsInvoiceProduct> invoiceProducts = listProductRows(invoiceIds);
        // 拆单模型允许spu行暂无sku明细，此类行不可发货，业务链路继续排除
        invoiceProducts = invoiceProducts.stream()
                .filter(pd -> CollUtil.isNotEmpty(pd.getSkuList()))
                .collect(Collectors.toList());
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(invoiceProducts, WmsInvoiceProduct::getPdId, "pdMainPath");
        return invoiceProducts;
    }

    /**
     * 查询单据展示用的产品信息
     *
     * <p>与 {@link #queryByOrderIds} 的区别是保留拆单产生的、尚无sku明细的纯spu产品行，
     * 使单据上能看到该spu；发货等业务链路仍走 queryByOrderIds。</p>
     *
     * @param invoiceId 出运计划单ID
     * @return 产品信息
     */
    public List<WmsInvoiceProduct> queryByOrderIdForView(Long invoiceId) {
        List<WmsInvoiceProduct> invoiceProducts = listProductRows(Collections.singletonList(invoiceId));
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(invoiceProducts, WmsInvoiceProduct::getPdId, "pdMainPath");
        return invoiceProducts;
    }

    /**
     * 查询多个单据的产品信息，保留尚无sku明细的纯spu产品行（口径同 {@link #queryByOrderIdForView}，不设主图）。
     *
     * <p>给"删掉本单全部产品行再按取到的数据写回"的链路用（撤回/作废重建）：
     * {@link #queryByOrderIds} 会过滤掉无sku的产品行，这类行一旦被删就再也写不回来。</p>
     *
     * @param invoiceIds 出运计划单ID
     * @return 产品信息（含无sku的纯spu行）
     */
    public List<WmsInvoiceProduct> queryByOrderIdsForRebuild(List<Long> invoiceIds) {
        return listProductRows(invoiceIds);
    }

    /**
     * 取产品行及其sku明细。
     *
     * <p>left join sku 表会给无sku的产品行合成一个全null的空壳sku，此处剔除空壳，
     * 让 skuList 是否为空等价于该产品行是否真实存在sku明细。</p>
     *
     * @param invoiceIds 出运计划单ID集合
     * @return 产品信息
     */
    private List<WmsInvoiceProduct> listProductRows(List<Long> invoiceIds) {
        WmsInvoiceProductSelVo invoiceProductSelVo = new WmsInvoiceProductSelVo();
        invoiceProductSelVo.setInvoiceIdList(invoiceIds);
        List<WmsInvoiceProduct> invoiceProducts = baseMapper.queryByInvoiceProductSelVo(invoiceProductSelVo);
        invoiceProducts.forEach(pd -> pd.setSkuList(CollUtil.emptyIfNull(pd.getSkuList()).stream()
                .filter(sku -> Objects.nonNull(sku.getInvoiceProductSkuId()))
                .collect(Collectors.toList())));
        return invoiceProducts;
    }

    /**
     * 查询产品信息
     *
     * @param invoiceId 出运计划单ID
     * @return 产品信息
     */
    public List<WmsInvoiceProduct> queryByOrderId(Long invoiceId) {
        return queryByOrderIds(Collections.singletonList(invoiceId));
    }

    /**
     * 查询产品行与 SKU 明细，不设置产品主图。
     *
     * <p>供分配等纯业务链路使用：只消费产品行身份与 SKU 备货数量，
     * 跳过产品主图查询，减少一次无业务消费方的库访问。</p>
     *
     * @param invoiceId 出运计划单 ID
     * @return 出运计划单产品行（含 SKU 明细）
     */
    public List<WmsInvoiceProduct> queryByOrderIdForAllocation(Long invoiceId) {
        WmsInvoiceProductSelVo invoiceProductSelVo = new WmsInvoiceProductSelVo();
        invoiceProductSelVo.setInvoiceIdList(Collections.singletonList(invoiceId));
        return baseMapper.queryByInvoiceProductSelVo(invoiceProductSelVo);
    }

    /**
     * 查询产品信息 - 分页
     *
     * @param invoiceId          出运计划单ID
     * @param pageVO             分页参数
     * @param filterSendEmptyNum 是否过滤空数据
     * @return 产品信息
     */
    public Page<WmsInvoiceProduct> pageByOrderId(Long invoiceId, PageVO pageVO, boolean filterSendEmptyNum) {
        Page<WmsInvoiceProduct> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        Page<WmsInvoiceProduct> pageResult = baseMapper.pageByOrderId(page, invoiceId, filterSendEmptyNum);
        return pageResult;
    }

    /**
     * 查询产品信息 - 列表
     *
     * @param invoiceId          出运计划单id
     * @param filterSendEmptyNum
     * @return
     */
    public List<WmsInvoiceProduct> listByOrderId(Long invoiceId, boolean filterSendEmptyNum) {
        return baseMapper.pageByOrderId(invoiceId, filterSendEmptyNum);
    }


    /**
     * 新发货单的产品信息提取
     * 主要提取已发数量和实发数量
     * 已发数量：销售订单所有生效出运计划单的已承载数量之和（执行中已审批单按本单已发，已完成单按实际出库）
     * 应发数量：订单数量 - 已发数量
     *
     * @param saleId 销售订单ID
     * @return 产品信息
     */
    public List<WmsInvoiceProduct> queryNewPdList(Long saleId, Long invoiceId, Integer sourceOrderType, Long sourceOrderId) {
//        List<WmsInvoiceProduct> invoiceProducts = baseMapper.queryNewPdList(saleId, invoiceId, sourceOrderType, sourceOrderId);
        // 现有的产品信息
        List<WmsInvoiceProduct> wmsInvoiceProductList = queryByOrderId(invoiceId);
        // 深拷贝后再修改数量：mybatis一级缓存会复用同事务内相同查询的结果对象，
        // 直接修改会导致审批生成拣配包装单时(相同查询)拿到被重置的标品赠品数量
        wmsInvoiceProductList = copyProductAndSku(wmsInvoiceProductList);
        // 一次聚合查询取同源生效出运计划的已发数量汇总（含 release v5.20.0 标品/赠品拆分口径）
        List<WmsInvoiceShipmentSummary> summaries = baseMapper.queryAllEffectiveSourceShipmentSummary(
                sourceOrderType, sourceOrderId);
        Map<String, WmsInvoiceShipmentSummary> historySkuMap = summaries.stream().collect(Collectors.toMap(
                summary -> summary.getPdId() + ":" + summary.getSkuPdId() + ":" + summary.getStockUpType(),
                summary -> summary, (left, right) -> {
                    left.setDirectQty(nullToZero(left.getDirectQty()).add(nullToZero(right.getDirectQty())));
                    left.setNonDirectQty(nullToZero(left.getNonDirectQty()).add(nullToZero(right.getNonDirectQty())));
                    left.setPlannedQty(nullToZero(left.getPlannedQty()).add(nullToZero(right.getPlannedQty())));
                    left.setSentNormalQty(nullToZero(left.getSentNormalQty()).add(nullToZero(right.getSentNormalQty())));
                    left.setSentGiveawayQty(nullToZero(left.getSentGiveawayQty()).add(nullToZero(right.getSentGiveawayQty())));
                    left.setCarriedQty(nullToZero(left.getCarriedQty()).add(nullToZero(right.getCarriedQty())));
                    left.setCarriedNormalQty(nullToZero(left.getCarriedNormalQty()).add(nullToZero(right.getCarriedNormalQty())));
                    left.setCarriedGiveawayQty(nullToZero(left.getCarriedGiveawayQty()).add(nullToZero(right.getCarriedGiveawayQty())));
                    return left;
                }));
        for (WmsInvoiceProduct wmsInvoiceProduct : wmsInvoiceProductList) {
            for (WmsInvoiceProductSku wmsInvoiceProductSku : wmsInvoiceProduct.getSkuList()) {
                String skuStockUpKey = wmsInvoiceProduct.getPdId() + ":" + wmsInvoiceProductSku.getSkuPdId()
                        + ":" + (wmsInvoiceProductSku.getStockUp() == null ? 0 : wmsInvoiceProductSku.getStockUp());
                WmsInvoiceShipmentSummary summary = historySkuMap.get(skuStockUpKey);
                BigDecimal skuPlanShipmentCount = summary == null ? BigDecimal.ZERO
                        : nullToZero(summary.getCarriedQty());
                wmsInvoiceProductSku.setSkuSentCount(skuPlanShipmentCount);
                wmsInvoiceProductSku.setSkuShouldBeCount(wmsInvoiceProductSku.getSkuOrderNum().subtract(skuPlanShipmentCount));
                if (wmsInvoiceProductSku.getSkuShouldBeCount().compareTo(BigDecimal.ZERO) < 0) {
                    wmsInvoiceProductSku.setSkuShouldBeCount(BigDecimal.ZERO);
                }
                // 设置已发送标品/赠品数量：与 skuSentCount 同口径的已承载分列（回退口径按先标品后赠品分配），
                // 保证 恒等式 skuSentCount = skuSentNormalQuantity + skuSentGiveawayQuantity
                wmsInvoiceProductSku.setSkuSentNormalQuantity(
                        summary == null ? BigDecimal.ZERO : nullToZero(summary.getCarriedNormalQty()));
                wmsInvoiceProductSku.setSkuSentGiveawayQuantity(
                        summary == null ? BigDecimal.ZERO : nullToZero(summary.getCarriedGiveawayQty()));
                // 新单的标品/赠品数量从零开始，由前端按已发拆分重新填写
                wmsInvoiceProductSku.setNormalQuantity(BigDecimal.ZERO);
                wmsInvoiceProductSku.setGiveawayQuantity(BigDecimal.ZERO);
            }
        }
        return wmsInvoiceProductList;
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 深拷贝出运计划单产品及sku信息
     *
     * @param productList 产品信息
     * @return 拷贝后的产品信息
     */
    private List<WmsInvoiceProduct> copyProductAndSku(List<WmsInvoiceProduct> productList) {
        List<WmsInvoiceProduct> copyList = Lists.newArrayList();
        for (WmsInvoiceProduct product : productList) {
            WmsInvoiceProduct productCopy = new WmsInvoiceProduct();
            BeanUtils.copyProperties(product, productCopy);
            List<WmsInvoiceProductSku> skuList = product.getSkuList();
            if (CollUtil.isNotEmpty(skuList)) {
                List<WmsInvoiceProductSku> skuCopyList = Lists.newArrayList();
                for (WmsInvoiceProductSku sku : skuList) {
                    WmsInvoiceProductSku skuCopy = new WmsInvoiceProductSku();
                    BeanUtils.copyProperties(sku, skuCopy);
                    skuCopyList.add(skuCopy);
                }
                productCopy.setSkuList(skuCopyList);
            }
            copyList.add(productCopy);
        }
        return copyList;
    }

    /**
     * 合并后更新子单产品信息
     *
     * @param pdList 母单的产品信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateChildPd(List<WmsInvoiceProduct> pdList) {
        // 子单发货单ID
        Set<Long> childBaseIdList = pdList.stream()
                .map(WmsInvoiceProduct::getSourceInvoiceId).collect(Collectors.toSet());
        // 产品SPU ID
        Set<Long> pdIdList = pdList.stream()
                .map(WmsInvoiceProduct::getPdId).collect(Collectors.toSet());
        // 以子发货单ID+产品SPU ID作为Key, 将母单的产品信息转Map
        Map<String, WmsInvoiceProduct> pdMap = pdList.stream()
                .collect(Collectors.toMap(WmsInvoiceProduct::sourceInvoiceIdPdId, d -> d));

        // 以子发货单ID+产品SPU ID + skuPdId作为Key, 将母单的产品信息转Map
        Map<String, WmsInvoiceProductSku> skuMap = new HashMap<>();
        for (WmsInvoiceProduct pd : pdList) {
            for (WmsInvoiceProductSku sku : pd.getSkuList()) {
                skuMap.put(pd.getSourceInvoiceId() + ":" + pd.getPdId() + ":" + sku.getSkuStockUpKey(), sku);
            }
        }


        WmsInvoiceProductSelVo invoiceProductSelVo = new WmsInvoiceProductSelVo();
        invoiceProductSelVo.setInvoiceIdList(childBaseIdList);
        invoiceProductSelVo.setPdIdList(pdIdList);
        // 子单的产品信息
        List<WmsInvoiceProduct> childPdList = baseMapper.queryByInvoiceProductSelVo(invoiceProductSelVo);
        List<WmsInvoiceProductSku> childPdSkuList = Lists.newArrayList();
        for (WmsInvoiceProduct pd : childPdList) {
            // 从母单Map中取出对应Key的产品信息
            WmsInvoiceProduct ppd = pdMap.get(pd.sourceInvoiceIdPdId());
            if (Objects.isNull(ppd)) {
                continue;
            }
            pd.setPrice(ppd.getPrice());
            pd.setAmount(ppd.getAmount());
            pd.setBcAmount(ppd.getBcAmount());

            for (WmsInvoiceProductSku sku : pd.getSkuList()) {
                String skuKey = pd.getSourceInvoiceId() + ":" + pd.getPdId() + ":" + sku.getSkuStockUpKey();
                WmsInvoiceProductSku wmsInvoiceProductSku = skuMap.get(skuKey);
                if (Objects.isNull(wmsInvoiceProductSku)) {
                    continue;
                }
                sku.setDirectDeliveryNum(wmsInvoiceProductSku.getDirectDeliveryNum());
                sku.setNonDirectDeliveryNum(wmsInvoiceProductSku.getNonDirectDeliveryNum());
                sku.setSkuSentNormalQuantity(wmsInvoiceProductSku.getSkuSentNormalQuantity());
                sku.setSkuSentGiveawayQuantity(wmsInvoiceProductSku.getSkuSentGiveawayQuantity());
                sku.setNormalQuantity(wmsInvoiceProductSku.getNormalQuantity());
                sku.setGiveawayQuantity(sku.getGiveawayQuantity());
                sku.setSkuPlannedShipmentCount(wmsInvoiceProductSku.getSkuPlannedShipmentCount());
                sku.setAmount(wmsInvoiceProductSku.getAmount());
                sku.setBcAmount(wmsInvoiceProductSku.getBcAmount());
                sku.setSkuFreezeCount(wmsInvoiceProductSku.getSkuFreezeCount());
                sku.setSkuFreezeDirectDeliveryNum(wmsInvoiceProductSku.getSkuFreezeDirectDeliveryNum());
                sku.setSkuFreezeNonDirectDeliveryNum(wmsInvoiceProductSku.getSkuFreezeNonDirectDeliveryNum());
                sku.setSkuSentCount(wmsInvoiceProductSku.getSkuSentCount());
                childPdSkuList.add(sku);
            }
        }
        // 2. 批量保存子出运计划单的产品金额和SKU本批数量、金额。
        updateBatchById(childPdList);

        // 更新子单产品sku信息
        wmsInvoiceProductSkuService.updatePartBatch(childPdSkuList);

        // 更新子单出运计划单货值信息
        Map<Long, List<WmsInvoiceProduct>> invoiceBaseMap = childPdList.stream().collect(Collectors.groupingBy(WmsInvoiceProduct::getSourceInvoiceId));
        for (Map.Entry<Long, List<WmsInvoiceProduct>> entry : invoiceBaseMap.entrySet()) {
            Long invoiceId = entry.getKey();
            BigDecimal amount = entry.getValue().stream()
                    .map(WmsInvoiceProduct::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            // bug修复，updateById会更新部分字段为null，此处修复bug
            wmsInvoiceService.update(new LambdaUpdateWrapper<>(WmsInvoiceBase.class)
                    .set(WmsInvoiceBase::getAmount, amount)
                    .set(WmsInvoiceBase::getBcAmount, entry.getValue().stream()
                            .map(WmsInvoiceProduct::getBcAmount).filter(Objects::nonNull)
                            .reduce(BigDecimal.ZERO, BigDecimal::add))
                    .eq(WmsInvoiceBase::getInvoiceId, invoiceId));
        }
        log.info("出运子单数量及货值同步完成，invoiceCount={}，skuCount={}", invoiceBaseMap.size(), childPdSkuList.size());
    }


    /**
     * 查询销售订单出货记录
     *
     * @param orderId 销售订单id
     * @return {@link BizProductEntryTraceVo }
     */
    public List<BizProductOutboundTraceVo> getInvoiceOutboundRecord(Long orderId) {
        List<BizProductOutboundTraceVo> outboundTraceVos = baseMapper.getInvoiceOutboundRecord(orderId);
        for (BizProductOutboundTraceVo outboundTraceVo : outboundTraceVos) {
            List<BizInvoiceOutboundTraceVo> invoiceOutboundList = outboundTraceVo.getInvoiceOutboundList();
            // 已发数量 取出运计划单产品计划发货数量
            BigDecimal sendCount = invoiceOutboundList.stream().map(BizInvoiceOutboundTraceVo::getSentCount).reduce(BigDecimal.ZERO, BigDecimal::add);
            outboundTraceVo.setSentCount(sendCount);
            // 订单数-已发数量=待发数量
            outboundTraceVo.setShouldBeCount(outboundTraceVo.getOrderNum().subtract(sendCount));
            if (outboundTraceVo.getShouldBeCount().compareTo(BigDecimal.ZERO) < 0) {
                outboundTraceVo.setShouldBeCount(BigDecimal.ZERO);
            }
        }
        return outboundTraceVos;
    }

    /**
     * 根据出运计划单删除出运计划单产品信息
     *
     * @param removeInvoiceIdList 出运计划单id集合
     */
    public void deleteByInvoiceIdList(List<Long> removeInvoiceIdList) {
        if (CollUtil.isEmpty(removeInvoiceIdList)) {
            return;
        }
        remove(new LambdaQueryWrapper<>(WmsInvoiceProduct.class)
                .in(WmsInvoiceProduct::getInvoiceId, removeInvoiceIdList));
    }

    /**
     * 处理SKU信息
     *
     * @param records
     * @param filterSendEmptyNum
     */
    public void handlerSkuInfo(List<WmsInvoiceProduct> records, boolean filterSendEmptyNum) {
        if (CollUtil.isEmpty(records) || !filterSendEmptyNum) {
            return;
        }

        for (WmsInvoiceProduct r : records) {
            List<WmsInvoiceProductSku> list = r.getSkuList().stream()
                    .filter(sku -> NumberCompareUtil.isGreaterThanZero(sku.getSkuPlannedShipmentCount()))
                    .toList();
            r.setSkuList(list);
        }
    }
}
