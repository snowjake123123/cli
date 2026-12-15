package com.huake.erp.wms.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsPackingParcelGroupRelationMapper;
import com.huake.erp.wms.entity.WmsPackingParcelGroupRelation;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import com.huake.erp.wms.vo.req.WmsProductParcelGroupRelation;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 拣配包装单产品与包裹关联表(WmsPackingParcelRelation)表服务实现类
 *
 * @author jiangzc
 * @since 2023-05-05
 */

@Service
public class WmsPackingParcelGroupRelationService
        extends ServiceImpl<WmsPackingParcelGroupRelationMapper, WmsPackingParcelGroupRelation> {


    /**
     * 更新商品与包裹的关联关系
     *
     * @param relationMap         关联关系Map
     * @param packingProductInfos 产品信息列表
     * @return 更新数据后的产品信息列表
     */
    public List<WmsPackingProduct> updateRelations(
            Map<Long, List<WmsProductParcelGroupRelation>> relationMap,
            Map<Long, Integer> groupCopyNumMap,
            List<WmsPackingProduct> packingProductInfos) {
        List<WmsPackingParcelGroupRelation> relationList = new ArrayList<>();

        //删除商品原有关联信息
        List<Long> packingProductIds = packingProductInfos.stream()
                .map(WmsPackingProduct::getPackingProductId).toList();
        if (CollUtil.isNotEmpty(packingProductIds)) {
            baseMapper.delete(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                    .in(WmsPackingParcelGroupRelation::getPackingProductId, packingProductIds));
        }

        //新增数据
        Set<Long> parcelGroupIds = relationMap.keySet();
        for (Long parcelGroupId : parcelGroupIds) {
            List<WmsProductParcelGroupRelation> productParcelRelations = relationMap.get(parcelGroupId);
            for (WmsProductParcelGroupRelation productParcelRelation : productParcelRelations) {
                WmsPackingParcelGroupRelation entity = new WmsPackingParcelGroupRelation();
                entity.setPackingProductId(productParcelRelation.getPackingProductId());
                entity.setParcelGroupId(parcelGroupId);
                entity.setPackingNum(productParcelRelation.getPackingNum());
                entity.setInitNum(productParcelRelation.getInitNum());
                relationList.add(entity);
            }
        }
        saveBatch(relationList);

        if (CollUtil.isNotEmpty(packingProductIds)) {
            List<WmsPackingParcelGroupRelation> newRelations = baseMapper.selectList(
                    new LambdaQueryWrapper<WmsPackingParcelGroupRelation>().
                            in(WmsPackingParcelGroupRelation::getPackingProductId, packingProductIds));
            //修改商品的打包数量
            if (CollUtil.isNotEmpty(newRelations)) {
                Map<Long, BigDecimal> collect = newRelations.stream()
                        .collect(Collectors.toMap(
                                WmsPackingParcelGroupRelation::getPackingProductId,
                                relation -> relation.getPackingNum()
                                        .multiply(BigDecimal.valueOf(groupCopyNumMap.getOrDefault(relation.getParcelGroupId(), 1))),
                                BigDecimal::add));
                buildProductionPackingStatus(packingProductInfos, collect);
            } else {
                unPackingAllProducts(packingProductInfos);
            }
        }

        return packingProductInfos;
    }

    private void unPackingAllProducts(List<WmsPackingProduct> packingProductInfos) {
        for (WmsPackingProduct packingProductInfo : packingProductInfos) {
            packingProductInfo.setPackingNum(BigDecimal.ZERO);
            packingProductInfo.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());
        }
    }

    public void buildProductionPackingStatus(List<WmsPackingProduct> packingProductInfos, Map<Long, BigDecimal> map) {
        for (WmsPackingProduct packingProductInfo : packingProductInfos) {
            if (map.containsKey(packingProductInfo.getPackingProductId())) {
                packingProductInfo.setPackingNum(map.get(packingProductInfo.getPackingProductId()));
                if (packingProductInfo.getNonDirectDeliveryNum()
                        .compareTo(map.get(packingProductInfo.getPackingProductId())) <= 0) {
                    packingProductInfo.setPackingStatus(WmsPackingStatusEnum.ALL_PACKING.getValue());
                } else {
                    packingProductInfo.setPackingStatus(WmsPackingStatusEnum.PART_PACKING.getValue());
                }
            } else {
                packingProductInfo.setPackingNum(BigDecimal.ZERO);
                packingProductInfo.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());
            }
        }
    }
}

