package com.huake.erp.business.service;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionOrderQueryMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.vo.resp.BizProductionQuantityRespVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * 生产任务单-基础信息(BizProductionOrderBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-04-04
 */

@Service
@Slf4j
public class BizProductionOrderQueryService extends ServiceImpl<BizProductionOrderQueryMapper, BizProductionOrderBase> {

    /**
     * 根据销售订单获取已经生产的产品数量
     * <p>
     * 审核状态为 审核通过
     * 或者
     * 单据状态 执行中、已完成、已关闭的单子
     *
     * @param saleIdList  销售订单id集合
     * @param skuPdIdList 查询的商品信息
     */
    public List<BizProductionQuantityRespVo> queryProductionQuantity(List<Long> saleIdList, List<Long> skuPdIdList) {

        // 查询生产数量
        List<BizProductionQuantityRespVo> productionOrderBaseList = baseMapper.queryProductionQuantity(saleIdList, skuPdIdList);

        // 组装返回所需数据
        List<BizProductionQuantityRespVo> result = Lists.newArrayList();
        Map<Long, List<BizProductionQuantityRespVo>> saleIdMap = productionOrderBaseList.stream().collect(Collectors.groupingBy(BizProductionQuantityRespVo::getSaleId));
        for (Map.Entry<Long, List<BizProductionQuantityRespVo>> entry : saleIdMap.entrySet()) {
            Long saleId = entry.getKey();
            List<BizProductionQuantityRespVo> saleSkuPdIdList = entry.getValue();
            Map<Long, BigDecimal> skuPdIdQuantityMap = saleSkuPdIdList.stream().collect(Collectors.groupingBy(BizProductionQuantityRespVo::getSkuPdId,
                    Collectors.reducing(BigDecimal.ZERO, BizProductionQuantityRespVo::getQuantity, BigDecimal::add)));

            BizProductionQuantityRespVo bizProductionQuantityRespVo = new BizProductionQuantityRespVo();
            bizProductionQuantityRespVo.setSaleId(saleId);
            List<BizProductionQuantityRespVo.BizProductionQuantityProductRespVo> productList = Lists.newArrayList();
            bizProductionQuantityRespVo.setProductList(productList);
            for (Map.Entry<Long, BigDecimal> skuEntry : skuPdIdQuantityMap.entrySet()) {
                BizProductionQuantityRespVo.BizProductionQuantityProductRespVo product = new BizProductionQuantityRespVo.BizProductionQuantityProductRespVo();
                product.setSkuPdId(skuEntry.getKey());
                product.setQuantity(skuEntry.getValue());
                productList.add(product);
            }
            result.add(bizProductionQuantityRespVo);
        }
        return result;
    }
}

