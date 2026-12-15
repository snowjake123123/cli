package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizSupplyPlanSaleOrderMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.req.BizSupplyPlanSaleProductVo;
import com.huake.erp.business.vo.resp.BizProductionQuantityRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizSupplyPlanQuantityProductRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.enums.SupplierTypeEnum;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 销售订单服务类
 *
 * @author heyangyang
 * @since 2023-05-30
 */
@Service
public class BizSupplyPlanSaleOrderService {

    @Resource
    private BizSupplyPlanSaleOrderMapper bizSupplyPlanSaleOrderMapper;
    @Resource
    private BizSaleOrderService bizSaleOrderService;
    @Resource
    private BizProductionOrderQueryService bizProductionOrderQueryService;

    /**
     * 获取销售订单(内销/外销) 供货计划单提交后的数据
     *
     * @param orderPage 查询参数
     * @return 分页数据
     */
    public BaseResult<Page<BizSaleOrderPageRespVo>> orderPage(BizSaleOrderPageVo orderPage) {
        if (Objects.nonNull(orderPage.getSaleType())
                && !Objects.equals(orderPage.getSaleType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                && !Objects.equals(orderPage.getSaleType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            return BaseResult.ofSuccess(new Page<>(orderPage.getPageNum(), orderPage.getPageSize()));
        }
        bizSaleOrderService.setParams(orderPage);
        Page<BizSaleOrderPageRespVo> page = new Page<>(orderPage.getPageNum(), orderPage.getPageSize());
        Page<BizSaleOrderPageRespVo> result = bizSupplyPlanSaleOrderMapper.orderPage(page, orderPage);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 获取销售订单对应的数据(内销/外销) 供货计划单提交后的数据
     *
     * @param bizSaleOrderPageVo 获取参数
     * @return 分页数据
     */
    public BaseResult<List<BizSupplyPlanQuantityProductRespVo>> productListResp(BizSupplyPlanSaleProductVo bizSaleOrderPageVo) {
        List<BizSupplyPlanQuantityProductRespVo> bizSupplyPlanProducts = productList(bizSaleOrderPageVo);
        // 获取待生产数量
        if (CollUtil.isEmpty(bizSupplyPlanProducts)) {
            return BaseResult.ofSuccess(bizSupplyPlanProducts);
        }
        List<Long> salePdIdList = bizSupplyPlanProducts.stream().map(BizSupplyPlanQuantityProductRespVo::getSaleId).toList();
        List<BizSupplyPlanProductSku> planProductSkuList = bizSupplyPlanProducts.stream().flatMap(bizSupplyPlanProduct -> bizSupplyPlanProduct.getSkuList().stream()).toList();
        List<Long> skuPdIdList = planProductSkuList.stream().map(BizSupplyPlanProductSku::getSkuPdId).toList();
        // 获取已经要生产的产品数量
        List<BizProductionQuantityRespVo> bizProductionQuantityRespList = Lists.newArrayList();
        if (Objects.equals(SupplierTypeEnum.MANUFACTURER.getType(), bizSaleOrderPageVo.getSupplierType())) {
            bizProductionQuantityRespList = bizProductionOrderQueryService.queryProductionQuantity(salePdIdList, skuPdIdList);
        }

        // 无生产数据
        if (CollUtil.isEmpty(bizProductionQuantityRespList)) {
            return BaseResult.ofSuccess(bizSupplyPlanProducts);
        }

        Map<Long, List<BizProductionQuantityRespVo.BizProductionQuantityProductRespVo>> salIdMap =
                bizProductionQuantityRespList.stream().collect(Collectors.toMap(BizProductionQuantityRespVo::getSaleId, o -> o.getProductList()));
        for (BizSupplyPlanQuantityProductRespVo bizSupplyPlanProduct : bizSupplyPlanProducts) {
            List<BizProductionQuantityRespVo.BizProductionQuantityProductRespVo> saleProductList = salIdMap.get(bizSupplyPlanProduct.getSaleId());
            Map<Long, BigDecimal> skuQuantity = saleProductList.stream().collect(Collectors.toMap(o -> o.getSkuPdId(), o -> o.getQuantity()));

            Long skuPdId = bizSupplyPlanProduct.getSkuList().get(0).getSkuPdId();
            BigDecimal reduce = bizSupplyPlanProduct.getSkuList().stream().map(BizSupplyPlanProductSku::getSkuNormalQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 计算待生产数量
            BigDecimal replenishmentQuantity = reduce.subtract(skuQuantity.getOrDefault(skuPdId, BigDecimal.ZERO));
            if (replenishmentQuantity.compareTo(BigDecimal.ZERO) < 0) {
                replenishmentQuantity = null;
            }
            bizSupplyPlanProduct.setNormalQuantity(replenishmentQuantity);
        }
        return BaseResult.ofSuccess(bizSupplyPlanProducts);
    }

    /**
     * 获取销售订单对应的数据(内销/外销) 供货计划单提交后的数据
     *
     * @param bizSaleOrderPageVo 获取参数
     * @return 数据
     */
    public List<BizSupplyPlanQuantityProductRespVo> productList(BizSupplyPlanSaleProductVo bizSaleOrderPageVo) {
        if (!Objects.equals(SupplierTypeEnum.MANUFACTURER.getType(), bizSaleOrderPageVo.getSupplierType())
                && !Objects.equals(SupplierTypeEnum.PURCHASE.getType(), bizSaleOrderPageVo.getSupplierType())) {
            return Lists.newArrayList();
        }
        bizSaleOrderPageVo.setStockUpList(List.of(BizPdStockUpEnum.PRODUCTION.getStockUp()));
        if (Objects.equals(SupplierTypeEnum.PURCHASE.getType(), bizSaleOrderPageVo.getSupplierType())) {
            bizSaleOrderPageVo.setStockUpList(List.of(BizPdStockUpEnum.PURCHASE.getStockUp(), BizPdStockUpEnum.REPERTORY_PURCHASE.getStockUp()));
        }

        bizSaleOrderPageVo.setOrgId(SecurityUtil.getUser().getOrgId());
        return bizSupplyPlanSaleOrderMapper.productList(bizSaleOrderPageVo);
    }
}
