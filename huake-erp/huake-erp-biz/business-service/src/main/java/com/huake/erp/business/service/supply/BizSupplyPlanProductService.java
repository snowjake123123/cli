package com.huake.erp.business.service.supply;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSupplyPlanProductMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanProductReqVo;
import com.huake.erp.business.vo.resp.supply.BizSupplyPlanProductHistoryVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-05
 */
@Service
public class BizSupplyPlanProductService extends ServiceImpl<BizSupplyPlanProductMapper, BizSupplyPlanProduct> {

    @Resource
    private BizSupplyPlanProductSkuService bizSupplyPlanProductSkuService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private BizSupplyPlanService bizSupplyPlanService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;

    /**
     * 根据spuId查询历史sku信息
     *
     * @param supplierId spuId集合
     * @return 满足条件的信息列表
     */
    public List<BizSupplyPlanProductHistoryVo> getHistoryPdsBySpuId(Long supplierId) {
        return baseMapper.getHistoryPdsBySpuId(supplierId);
    }

    /**
     * 查询销售订单对应供货计划单的供货方式
     *
     * @param saleId 销售订单id
     */
    public Set<Integer> getStockUpBySaleId(Long saleId) {
        return baseMapper.getStockUpBySaleId(saleId);
    }

    /**
     * 根据供货计划单id查询供货计划单产品关联
     *
     * @param id 供货计划单id
     * @return 供货计划单产品关联列表
     */
    public List<BizSupplyPlanProduct> listBySupplyPlanId(Long id) {
        if (Objects.isNull(id)) {
            return Collections.emptyList();
        }
        return listBySupplyPlanIdList(Collections.singletonList(id));
    }

    public List<BizSupplyPlanProduct> listBySupplyPlanIdList(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return baseMapper.listBySupplyPlanIds(ids);
    }

    /**
     * 查询源单对应的供货计划单快照
     *
     * @param sourceOrderId 源单id
     * @param saleType      源单类型  出口、内销
     * @return 快照信息
     */
    public List<BizSupplyPlanProduct> selectSupplyPlanProductSnapshot(Long sourceOrderId, Integer saleType) {
        return baseMapper.selectSupplyPlanProductSnapshot(sourceOrderId, saleType);
    }

    /**
     * 获取最新的供应商ID
     *
     * @param pdIds      产品ID集合
     * @param customerId 客户ID
     * @return
     */
    public Long getLatestSupplierId(List<Long> pdIds, Long customerId) {
        return baseMapper.getLatestSupplierId(pdIds, customerId, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 分页查询
     *
     * @param reqVo 请求参数
     * @return 查询结果
     */
    public Page<BizSupplyPlanProduct> page(BizSupplyPlanProductReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<BizSupplyPlanProduct> page = Page.of(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BizSupplyPlanProduct> pageData = baseMapper.page(page, reqVo);
        handlerSkuInfo(pageData.getRecords(), reqVo.getSupplyId());
        return pageData;
    }

    /**
     * 查询供货计划单产品信息（业务全量口径，不做展示过滤）
     * 提交落账/拆单等业务处理必须用本方法：拆单要把本次未选择（数量0）的候选sku行带下给新单
     *
     * @param supplyId 供货计划单ID
     * @return 供货计划单产品信息
     */
    public List<BizSupplyPlanProduct> getProductBySupplyPlanId(Long supplyId) {
        List<BizSupplyPlanProduct> list = baseMapper.getProductBySupplyPlanId(supplyId);
        handlerSkuInfo(list, supplyId);
        return list;
    }

    /**
     * 详情展示口径：执行中/已完成的供货计划单不展示未发货数据（拆单后展示规则）
     *
     * @param supplyId 供货计划单ID
     * @return 过滤后的供货计划单产品信息
     */
    public List<BizSupplyPlanProduct> getDisplayProductBySupplyPlanId(Long supplyId) {
        return filterUnsentProduct(getProductBySupplyPlanId(supplyId), supplyId);
    }

    /**
     * 拆单后详情展示：执行中/已完成的供货计划单不展示未发货数据
     * （sku行发货数量=0不展示；spu行下无已发货sku行则整行不展示）
     *
     * @param list     产品列表
     * @param supplyId 供货计划单id
     * @return 过滤后的产品列表
     */
    private List<BizSupplyPlanProduct> filterUnsentProduct(List<BizSupplyPlanProduct> list, Long supplyId) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        BizSupplyPlanBase supplyPlanBase = bizSupplyPlanService.getById(supplyId);
        if (Objects.isNull(supplyPlanBase)
            || BizOrderStatusEnum.UN_COMPLETED.getValue().equals(supplyPlanBase.getStatus())) {
            // 未完成单（拆单后的待填充新单等）全量展示
            return list;
        }
        list.removeIf(product -> {
            if (CollUtil.isEmpty(product.getSkuList())) {
                return true;
            }
            product.getSkuList().removeIf(sku -> AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity()).compareTo(BigDecimal.ZERO) <= 0);
            return CollUtil.isEmpty(product.getSkuList());
        });
        return list;
    }

    /**
     * 填充sku信息
     *
     * @param records  列表数据
     * @param supplyId 供货计划单ID
     */
    private void handlerSkuInfo(List<BizSupplyPlanProduct> records, Long supplyId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> productIdList = records.stream().map(BizSupplyPlanProduct::getProductId).toList();
        List<BizSupplyPlanProductSku> supplyPlanProductSkuList = bizSupplyPlanProductSkuService.getSupplyPlanProductSkuListByProductIdList(productIdList);
        if (CollUtil.isEmpty(supplyPlanProductSkuList)) {
            return;
        }
        records.forEach(record -> record.setSkuList(supplyPlanProductSkuList.stream().filter(sku -> sku.getProductId().equals(record.getProductId())).collect(Collectors.toList())));

        // 设置是否启用
        BizSupplyPlanBase supplyPlanBase = bizSupplyPlanService.checkAndGetById(supplyId);
        if (Objects.isNull(supplyPlanBase)) {
            return;
        }

        // 设置库存数据
        List<Long> skuPdIds = supplyPlanProductSkuList.stream().map(BizSupplyPlanProductSku::getSkuPdId).toList();
        List<PdInfoSku> enableSkus = pdInfoSkuService.getEnableSkuInfosByPdIds(skuPdIds);
        // 设置可用库存数据
        List<Long> stockUpSkuIdList = supplyPlanProductSkuList.stream()
                .map(BizSupplyPlanProductSku::getSkuPdId).filter(Objects::nonNull).toList();
        Map<Long, BigDecimal> pdInvMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(stockUpSkuIdList);
        List<Long> enableSkuIds = enableSkus.stream().map(PdInfoSku::getSkuPdId).toList();
        supplyPlanProductSkuList.forEach(s -> {
            if (Objects.isNull(s.getSkuSnapshotId()) || enableSkuIds.contains(s.getSkuPdId())) {
                s.setSkuIsEnabled(NumberConstants.ZERO);
            }
            s.setAvailableStock(pdInvMap.getOrDefault(s.getSkuPdId(), BigDecimal.ZERO));
        });
    }

}
