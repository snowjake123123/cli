package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.wms.dao.WmsOutQualityInspectionProductMapper;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionProductEditVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionProductPageVo;
import com.huake.erp.wms.vo.req.WmsOutQualityInspectionProductSelVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionProductDetailVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 出库检验单产品表 服务实现类
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Service
public class WmsOutQualityInspectionProductService extends ServiceImpl<WmsOutQualityInspectionProductMapper, WmsOutQualityInspectionProduct> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private WmsOutQualityInspectionProductSkuService inspectionProductSkuService;

    @Resource
    private WmsBatchSwitchService batchSwitchService;

    /**
     * 根据出库检验单id获取出库检验单产品信息
     *
     * @param pageVo 分页数据条件
     * @return 分页的出库检验单产品信息
     */
    public BaseResult<Page<WmsOutQualityInspectionProductDetailVo>> pageProduct(
            WmsOutQualityInspectionProductPageVo pageVo) {
        Page<WmsOutQualityInspectionProductDetailVo> page = new Page<>(pageVo.getPageNum(), pageVo.getPageSize());
        Page<WmsOutQualityInspectionProductDetailVo> result = baseMapper.page(page, pageVo);
        applyBatchOffSkuMerge(result.getRecords());
        setProductImg(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 根据出库检验单id集合获取出库检验单对应的商品信息
     *
     * @param inspectionIds 出库检验单id集合
     * @return 出库检验单：源单单号
     */
    public Map<Long, List<String>> getProductMapByInspectionIds(List<Long> inspectionIds) {
        if (CollUtil.isEmpty(inspectionIds)) {
            return Maps.newHashMap();
        }
        List<WmsOutQualityInspectionProductDetailVo> list = getVoByInspectionIds(inspectionIds);
        if (CollUtil.isEmpty(list)) {
            return Maps.newHashMap();
        }

        Map<Long, List<WmsOutQualityInspectionProduct>> map =
                list.stream().collect(Collectors.groupingBy(WmsOutQualityInspectionProduct::getInspectionId));

        // 组装返回需要的数据
        Map<Long, List<String>> result = Maps.newHashMap();
        for (Map.Entry<Long, List<WmsOutQualityInspectionProduct>> entry : map.entrySet()) {
            Set<String> codes = entry.getValue().stream()
                    .map(WmsOutQualityInspectionProduct::getSourceBillCode).collect(Collectors.toSet());
            result.put(entry.getKey(), Lists.newArrayList(codes));
        }

        return result;
    }


    /**
     * 根据出库检验单id集合获取出库检验单对应的商品信息
     *
     * @param idList 主键id
     * @return 出库检验单：源单单号
     */
    public List<WmsOutQualityInspectionProductDetailVo> getProductByPrimaryKey(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return Lists.newArrayList();
        }
        WmsOutQualityInspectionProductSelVo selVo = new WmsOutQualityInspectionProductSelVo();
        selVo.setIdList(idList);
        List<WmsOutQualityInspectionProductDetailVo> list = baseMapper.getVoByInspectionIds(selVo);
        if (CollUtil.isEmpty(list)) {
            return Lists.newArrayList();
        }
        applyBatchOffSkuMerge(list);
        setProductImg(list);
        return list;
    }

    /**
     * 出库检验单 产品更新
     *
     * @param products 产品信息
     */
    public void updateBatch(List<WmsOutQualityInspectionProductEditVo> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }

        // 批次关闭组织前端提交 SKU 级汇总行，这里按隐藏批次行送检基数先进先出分摊回批次行
        if (!batchSwitchService.enabled()) {
            products.forEach(product -> product.setSkuList(
                    redistributeSkuRows(product.getId(), product.getSkuList())));
        }

        List<WmsOutQualityInspectionProduct> updateProducts = Lists.newArrayList();
        for (WmsOutQualityInspectionProductEditVo product : products) {
            for (WmsOutQualityInspectionProductSku sku : product.getSkuList()) {
                if (Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.ALL_INSPECTION.getValue())) {
                    sku.setProportion(new BigDecimal(NumberConstants.ONE_HUNDRED));
                }
            }
            WmsOutQualityInspectionProduct update = new WmsOutQualityInspectionProduct();
            BeanUtil.copyProperties(product, update);
            updateProducts.add(update);
        }
        // SPU 仅更新质检结果
        updateBatchById(updateProducts);
        List<WmsOutQualityInspectionProductSku> skuList = products.stream().flatMap(product -> product.getSkuList().stream()).collect(Collectors.toList());
        // 批次字段为送检时的只读快照：置空后 MyBatis-Plus 非空更新策略会跳过这些列，保留库内快照
        for (WmsOutQualityInspectionProductSku sku : skuList) {
            sku.setSystemBatchNo(null);
            sku.setSystemBatchType(null);
            sku.setExternalBatchNo(null);
        }
        // SKU 更新质检结果、合格数量等字段
        inspectionProductSkuService.updateBatchById(skuList);
    }

    /**
     * 根据出库检验单主键id集合获取出库检验单产品
     *
     * @param inspectionIds 出库检验单主键id集合
     * @return 出库检验单产品集合
     */
    public List<WmsOutQualityInspectionProductDetailVo> getVoByInspectionIds(List<Long> inspectionIds) {
        WmsOutQualityInspectionProductSelVo selVo = new WmsOutQualityInspectionProductSelVo();
        selVo.setInspectionIdList(inspectionIds);
        List<WmsOutQualityInspectionProductDetailVo> list = baseMapper.getVoByInspectionIds(selVo);
        applyBatchOffSkuMerge(list);
        return list;
    }

    /**
     * 根据出库检验单主键id集合获取出库检验单产品-带产品主图
     *
     * @param inspectionIds 出库检验单主键id集合
     * @return 出库检验单产品集合
     */
    public List<WmsOutQualityInspectionProductDetailVo> getVoByInspectionIdsWithPdMainPath(List<Long> inspectionIds) {
        List<WmsOutQualityInspectionProductDetailVo> detailVos = getVoByInspectionIds(inspectionIds);
        setProductImg(detailVos);
        return detailVos;
    }

    /**
     * 设置商品信息
     *
     * @param records 出库检验单商品信息
     */
    private void setProductImg(List<WmsOutQualityInspectionProductDetailVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, WmsOutQualityInspectionProductDetailVo::getPdId, "pdMainPath");
    }

    /**
     * 删除出库检验单产品
     *
     * @param removeInspectionIdList 出库检验单id集合
     */
    public void removeByInspectionIdList(List<Long> removeInspectionIdList) {
        if (CollUtil.isEmpty(removeInspectionIdList)) {
            return;
        }
        remove(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getInspectionId, removeInspectionIdList));
    }

    /**
     * 根据出库检验单id获取出库检验单产品信息
     *
     * @param inspectionId 出库检验单id
     * @return 分页的出库检验单产品信息
     */
    public BaseResult<List<WmsOutQualityInspectionProductDetailVo>> listProduct(Long inspectionId) {
        WmsOutQualityInspectionProductPageVo productPageVo = new WmsOutQualityInspectionProductPageVo();
        productPageVo.setInspectionId(inspectionId);
        List<WmsOutQualityInspectionProductDetailVo> result = baseMapper.list(productPageVo);
        applyBatchOffSkuMerge(result);
        setProductImg(result);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 批次关闭组织把批次子行按 SKU 聚合展示：数量求和、批次字段置空，前端不感知隐藏批次行。
     *
     * @param products 产品明细集合
     */
    private void applyBatchOffSkuMerge(List<WmsOutQualityInspectionProductDetailVo> products) {
        if (batchSwitchService.enabled() || CollUtil.isEmpty(products)) {
            return;
        }
        products.forEach(product -> product.setSkuList(mergeSkuRows(product.getSkuList())));
    }

    private List<WmsOutQualityInspectionProductSku> mergeSkuRows(List<WmsOutQualityInspectionProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return skuList;
        }
        Map<Long, List<WmsOutQualityInspectionProductSku>> bySku = new LinkedHashMap<>();
        List<WmsOutQualityInspectionProductSku> kept = new ArrayList<>();
        for (WmsOutQualityInspectionProductSku sku : skuList) {
            if (sku.getSkuPdId() == null) {
                kept.add(sku);
            } else {
                bySku.computeIfAbsent(sku.getSkuPdId(), key -> new ArrayList<>()).add(sku);
            }
        }
        for (List<WmsOutQualityInspectionProductSku> group : bySku.values()) {
            WmsOutQualityInspectionProductSku merged = group.get(0);
            merged.setId(group.stream().map(WmsOutQualityInspectionProductSku::getId)
                    .filter(Objects::nonNull).min(Long::compareTo).orElse(merged.getId()));
            BigDecimal inspectionNum = group.stream().map(WmsOutQualityInspectionProductSku::getInspectionNum)
                    .map(this::positive).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal qualifiedNum = group.stream().map(WmsOutQualityInspectionProductSku::getQualifiedNum)
                    .map(this::positive).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal unqualifiedNum = group.stream().map(WmsOutQualityInspectionProductSku::getUnqualifiedNum)
                    .map(this::positive).reduce(BigDecimal.ZERO, BigDecimal::add);
            merged.setOrderNum(group.stream().map(WmsOutQualityInspectionProductSku::getOrderNum)
                    .map(this::positive).reduce(BigDecimal.ZERO, BigDecimal::add));
            merged.setShipmentQuantityNum(group.stream().map(WmsOutQualityInspectionProductSku::getShipmentQuantityNum)
                    .map(this::positive).reduce(BigDecimal.ZERO, BigDecimal::add));
            merged.setInspectionNum(inspectionNum);
            merged.setQualifiedNum(qualifiedNum);
            merged.setUnqualifiedNum(unqualifiedNum);
            merged.setQualifiedRate(qualifiedRate(qualifiedNum, inspectionNum));
            merged.setInspectionResult(mergedInspectionResult(group));
            merged.setUnqualifiedReason(group.stream().map(WmsOutQualityInspectionProductSku::getUnqualifiedReason)
                    .filter(reason -> reason != null && !reason.isBlank()).findFirst().orElse(null));
            // 批次身份字段置空，批次关闭组织不向前端暴露批次值
            merged.setSystemBatchNo("");
            merged.setSystemBatchType(null);
            merged.setExternalBatchNo("");
            kept.add(merged);
        }
        return kept;
    }

    private Integer mergedInspectionResult(List<WmsOutQualityInspectionProductSku> group) {
        boolean allQualified = group.stream().allMatch(sku ->
                Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue()));
        boolean unQualified = group.stream().allMatch(sku ->
                Objects.equals(sku.getInspectionResult(), WmsInspectionResultEnum.UN_QUALIFIED.getValue()));
        if (allQualified) {
            return WmsInspectionResultEnum.ALL_QUALIFIED.getValue();
        }
        if (unQualified) {
            return WmsInspectionResultEnum.UN_QUALIFIED.getValue();
        }
        return WmsInspectionResultEnum.PART_QUALIFIED.getValue();
    }

    /**
     * 批次关闭组织把 SKU 级质检结果按隐藏批次行的送检基数先进先出分摊回批次行。
     *
     * @param inspectionProductId 检验产品行 ID
     * @param skuRows 前端提交的 SKU 级行集合
     * @return 分摊后的隐藏批次行集合
     */
    private List<WmsOutQualityInspectionProductSku> redistributeSkuRows(
            Long inspectionProductId, List<WmsOutQualityInspectionProductSku> skuRows) {
        if (CollUtil.isEmpty(skuRows)) {
            return skuRows;
        }
        List<WmsOutQualityInspectionProductSku> hiddenRows = inspectionProductSkuService.list(
                new LambdaQueryWrapper<WmsOutQualityInspectionProductSku>()
                        .eq(WmsOutQualityInspectionProductSku::getInspectionProductId, inspectionProductId)
                        .orderByAsc(WmsOutQualityInspectionProductSku::getId));
        Map<Long, List<WmsOutQualityInspectionProductSku>> hiddenBySku = hiddenRows.stream()
                .filter(row -> row.getSkuPdId() != null)
                .collect(Collectors.groupingBy(WmsOutQualityInspectionProductSku::getSkuPdId));
        List<WmsOutQualityInspectionProductSku> result = new ArrayList<>();
        for (WmsOutQualityInspectionProductSku merged : skuRows) {
            List<WmsOutQualityInspectionProductSku> batchRows = merged.getSkuPdId() == null
                    ? null : hiddenBySku.get(merged.getSkuPdId());
            if (CollUtil.isEmpty(batchRows)) {
                // 找不到隐藏批次行时保持原行直接更新，避免历史数据丢失录入
                result.add(merged);
                continue;
            }
            distributeInspectionResult(merged, batchRows, result);
        }
        return result;
    }

    private void distributeInspectionResult(WmsOutQualityInspectionProductSku merged,
                                            List<WmsOutQualityInspectionProductSku> batchRows,
                                            List<WmsOutQualityInspectionProductSku> result) {
        BigDecimal qualifiedRemain = positive(merged.getQualifiedNum());
        BigDecimal unqualifiedRemain = positive(merged.getUnqualifiedNum());
        for (int index = 0; index < batchRows.size(); index++) {
            WmsOutQualityInspectionProductSku batchRow = batchRows.get(index);
            // 最后一行兜底承接全部剩余数量，保证 SKU 合计不丢失
            BigDecimal basis = index == batchRows.size() - 1 ? qualifiedRemain.add(unqualifiedRemain)
                    : positive(batchRow.getShipmentQuantityNum());
            BigDecimal qualified = qualifiedRemain.min(basis);
            BigDecimal unqualified = unqualifiedRemain.min(basis.subtract(qualified));
            BigDecimal inspectionNum = qualified.add(unqualified);
            WmsOutQualityInspectionProductSku update = new WmsOutQualityInspectionProductSku();
            update.setId(batchRow.getId());
            update.setInspectionNum(inspectionNum);
            update.setQualifiedNum(qualified);
            update.setUnqualifiedNum(unqualified);
            update.setQualifiedRate(qualifiedRate(qualified, inspectionNum));
            update.setInspectionResult(merged.getInspectionResult());
            update.setUnqualifiedReason(merged.getUnqualifiedReason());
            update.setProportion(merged.getProportion());
            result.add(update);
            qualifiedRemain = qualifiedRemain.subtract(qualified);
            unqualifiedRemain = unqualifiedRemain.subtract(unqualified);
        }
    }

    private BigDecimal qualifiedRate(BigDecimal qualifiedNum, BigDecimal inspectionNum) {
        if (inspectionNum.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal rate = AmountUtil.divideSevenPlaces(qualifiedNum, inspectionNum);
        return AmountUtil.multiplyFourPlaces(rate, new BigDecimal(NumberConstants.ONE_HUNDRED));
    }

    private BigDecimal positive(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
