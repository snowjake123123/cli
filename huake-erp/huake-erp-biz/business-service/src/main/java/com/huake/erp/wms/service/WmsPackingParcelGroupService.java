package com.huake.erp.wms.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsPackingParcelGroupMapper;
import com.huake.erp.wms.entity.WmsPackingParcel;
import com.huake.erp.wms.entity.WmsPackingParcelGroup;
import com.huake.erp.wms.entity.WmsPackingParcelGroupRelation;
import com.huake.erp.wms.entity.WmsPackingProduct;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;


/**
 * 拣配包装单包裹信息表(BizFactoryInvoicePackingParcel)表服务实现类
 *
 * @author jiangzc
 * @since 2023-05-05
 */

@Service
public class WmsPackingParcelGroupService extends ServiceImpl<WmsPackingParcelGroupMapper, WmsPackingParcelGroup> {


    @Resource
    private WmsPackingParcelService packingParcelService;

    @Resource
    private WmsPackingParcelGroupRelationService packingParcelGroupRelationService;

    public void resetParcelGroupAndParcels(List<WmsPackingProduct> packingProductInfos,
                                           List<WmsPackingParcelGroup> packingParcelGroups,
                                           List<WmsPackingParcel> packingParcels) {
        List<Long> packingProductIds = packingProductInfos.stream()
                .map(WmsPackingProduct::getPackingProductId).toList();
        if (CollUtil.isNotEmpty(packingProductIds)) {
            List<WmsPackingParcelGroupRelation> groupRelations = packingParcelGroupRelationService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                            .in(WmsPackingParcelGroupRelation::getPackingProductId, packingProductIds));
            if (CollUtil.isNotEmpty(groupRelations)) {
                List<Long> groupIds = groupRelations.stream().map(WmsPackingParcelGroupRelation::getParcelGroupId).toList();
                // 删除关联包装信息
                packingParcelService.deleteParcelsByGroupIds(groupIds);

                // 删除关联包裹信息
                baseMapper.deleteByIds(groupIds);
            }
        }

        // 数据新增
        saveBatch(packingParcelGroups);
        packingParcelService.saveBatch(packingParcels);
    }

    /**
     * 删除产品行关联的全部包裹组、包裹及关联关系，不重置产品行打包状态（由调用方决定）。
     *
     * @param packingProductInfos 拣配包装产品行集合
     */
    public void deleteParcelsByGroups(List<WmsPackingProduct> packingProductInfos) {
        List<Long> packingProductIds = packingProductInfos.stream()
                .map(WmsPackingProduct::getPackingProductId).toList();

        if (CollUtil.isNotEmpty(packingProductIds)) {
            LambdaQueryWrapper<WmsPackingParcelGroupRelation> relationQuery =
                    new LambdaQueryWrapper<WmsPackingParcelGroupRelation>()
                            .in(WmsPackingParcelGroupRelation::getPackingProductId, packingProductIds);
            List<WmsPackingParcelGroupRelation> groupRelations =
                    packingParcelGroupRelationService.getBaseMapper().selectList(relationQuery);
            if (CollUtil.isNotEmpty(groupRelations)) {
                List<Long> groupIds = groupRelations.stream().map(WmsPackingParcelGroupRelation::getParcelGroupId).toList();
                // 删除关联包装信息
                packingParcelService.deleteParcelsByGroupIds(groupIds);

                // 删除关联包裹信息
                baseMapper.deleteByIds(groupIds);
            }
            // 同步删除包裹组关联关系，避免产品行仍指向已删除的包裹组
            packingParcelGroupRelationService.getBaseMapper().delete(relationQuery);
        }

    }

}

