package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingPackingParcelGroupRelationMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingMaterial;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcelGroupRelation;
import com.huake.erp.pm.vo.resp.PmOutsourcingPackingParcelGroupRelationResp;
import com.huake.erp.wms.enums.WmsPackingStatusEnum;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2025-08-23
 */
@Service
public class PmOutsourcingPackingParcelGroupRelationService extends ServiceImpl<PmOutsourcingPackingParcelGroupRelationMapper, PmOutsourcingPackingParcelGroupRelation>
        implements IService<PmOutsourcingPackingParcelGroupRelation> {
    public void insertRelation(Map<Long, Integer> groupCopyNumMap,
                               List<PmOutsourcingPackingMaterial> meterialList,
                               Map<Long, List<PmOutsourcingPackingParcelGroupRelationResp>> relationMap) {

        // 构建包裹与物料关联关系
        List<PmOutsourcingPackingParcelGroupRelation> relationList = new ArrayList<>();
        Set<Long> parcelGroupIds = relationMap.keySet();
        for (Long parcelGroupId : parcelGroupIds) {
            List<PmOutsourcingPackingParcelGroupRelationResp> productParcelRelations = relationMap.get(parcelGroupId);
            for (PmOutsourcingPackingParcelGroupRelationResp productParcelRelation : productParcelRelations) {
                PmOutsourcingPackingParcelGroupRelation entity = new PmOutsourcingPackingParcelGroupRelation();
                entity.setPackingMaterialId(productParcelRelation.getMaterialId());
                entity.setParcelGroupId(parcelGroupId);
                entity.setPackingNum(productParcelRelation.getPackingNum());
                relationList.add(entity);
            }
        }
        saveBatch(relationList);

        // 修改物料中打包数量及打包状态
        Map<Long, BigDecimal> meterialPackingNumMap = relationList.stream().collect(Collectors.toMap(
                PmOutsourcingPackingParcelGroupRelation::getPackingMaterialId,
                relation -> relation.getPackingNum().multiply(BigDecimal.valueOf(groupCopyNumMap.getOrDefault(relation.getParcelGroupId(), 1))), BigDecimal::add
        ));
        for (PmOutsourcingPackingMaterial material : meterialList) {
            if (meterialPackingNumMap.containsKey(material.getMaterialId())) {
                material.setPackingNum(meterialPackingNumMap.get(material.getMaterialId()));
                if (material.getSendNum().compareTo(meterialPackingNumMap.get(material.getMaterialId())) <= 0) {
                    material.setPackingStatus(WmsPackingStatusEnum.ALL_PACKING.getValue());
                } else {
                    material.setPackingStatus(WmsPackingStatusEnum.PART_PACKING.getValue());
                }
            } else {
                material.setPackingNum(BigDecimal.ZERO);
                material.setPackingStatus(WmsPackingStatusEnum.UN_PACKING.getValue());
            }
        }
    }

    public void updateRelations(Map<Long, List<PmOutsourcingPackingParcelGroupRelationResp>> relationMap,
                                Map<Long, Integer> groupCopyNumMap,
                                List<PmOutsourcingPackingMaterial> materialList) {
        // 删除历史关联信息
        List<Long> materialIds = materialList.stream().map(PmOutsourcingPackingMaterial::getMaterialId).toList();
        if (CollUtil.isNotEmpty(materialIds)) {
            baseMapper.delete(new LambdaQueryWrapper<PmOutsourcingPackingParcelGroupRelation>()
                    .in(PmOutsourcingPackingParcelGroupRelation::getPackingMaterialId, materialIds));
        }

        // 新增数据
        insertRelation(groupCopyNumMap, materialList, relationMap);
    }

    public void deleteRelationByParcelIds(List<Long> parcelIds) {
        baseMapper.delete(new LambdaQueryWrapper<PmOutsourcingPackingParcelGroupRelation>()
                .in(PmOutsourcingPackingParcelGroupRelation::getParcelGroupId, parcelIds));
    }

    /**
     * 根据包裹组id查询
     *
     * @param parcelGroupIdList 包裹组id
     */
    public List<PmOutsourcingPackingParcelGroupRelation> getByGroupId(List<Long> parcelGroupIdList) {
        if (CollUtil.isEmpty(parcelGroupIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<PmOutsourcingPackingParcelGroupRelation>()
                .in(PmOutsourcingPackingParcelGroupRelation::getParcelGroupId, parcelGroupIdList));
    }
}
