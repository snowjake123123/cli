package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsParcelGroupMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroup;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsParcelGroupRelation;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroup;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentUpdateParcelGroupRelation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author jiangzc
 * @since 2024-12-24
 */
@Service
public class WmsDeclarationDocumentsParcelGroupService extends ServiceImpl<WmsDeclarationDocumentsParcelGroupMapper,
        WmsDeclarationDocumentsParcelGroup> {

    @Resource
    private WmsDeclarationDocumentsParcelGroupRelationService documentsParcelGroupRelationService;

    public List<WmsDeclarationDocumentUpdateParcelGroup> findParcelGroupsByDocumentIds(List<Long> documentIds) {
        return baseMapper.findParcelGroupsByDocumentIds(documentIds);
    }


    public List<WmsDeclarationDocumentUpdateParcelGroup> findParcelGroupsByDocumentIdsAndMergedStatus(List<Long> documentIds, Boolean productMergedStatus) {
        return baseMapper.findParcelGroupsByDocumentIdsAndMergedStatus(documentIds, productMergedStatus);
    }

    @Transactional(rollbackFor = Exception.class)
    public void resetParcelGroupAndRelations(Long documentId, List<WmsDeclarationDocumentUpdateParcelGroup> parcels, Boolean productMergeStatus) {
        // 删除所有报关产品关联信息
        List<WmsDeclarationDocumentsParcelGroup> oldParcelGroups = baseMapper
                .selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroup>()
                        .eq(WmsDeclarationDocumentsParcelGroup::getDocumentId, documentId));
        List<Long> delParcelGroupIds;
        if (Boolean.FALSE.equals(productMergeStatus)) {
            delParcelGroupIds = oldParcelGroups.stream().map(WmsDeclarationDocumentsParcelGroup::getParcelGroupId).toList();
        } else {
            delParcelGroupIds = oldParcelGroups.stream()
                    .filter(item -> Boolean.TRUE.equals(item.getProductMergedStatus()))
                    .map(WmsDeclarationDocumentsParcelGroup::getParcelGroupId).toList();
        }
        if (CollUtil.isNotEmpty(delParcelGroupIds)) {
            documentsParcelGroupRelationService.getBaseMapper()
                    .delete(new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroupRelation>()
                            .in(WmsDeclarationDocumentsParcelGroupRelation::getParcelGroupId, delParcelGroupIds));
            baseMapper.deleteByIds(delParcelGroupIds);
        }

        // 构建新数据
        Map<Long, List<WmsDeclarationDocumentUpdateParcelGroupRelation>> relationMap = new HashMap<>();
        if (CollUtil.isNotEmpty(parcels)) {
            List<WmsDeclarationDocumentUpdateParcelGroup> parcelGroups = parcels.stream()
                    .sorted(Comparator.comparingInt(WmsDeclarationDocumentUpdateParcelGroup::getSort))
                    .toList();
            List<WmsDeclarationDocumentsParcelGroup> packingParcelGroupEntities = new ArrayList<>();
            for (WmsDeclarationDocumentUpdateParcelGroup parcelGroup : parcelGroups) {
                // 对包裹进行重组
                WmsDeclarationDocumentsParcelGroup parcelGroupEntity = new WmsDeclarationDocumentsParcelGroup();
                BeanUtil.copyProperties(parcelGroup, parcelGroupEntity);
                long parcelGroupId = IdWorker.getId();
                parcelGroupEntity.setParcelGroupId(parcelGroupId);
                if (ObjectUtil.isNotNull(parcelGroupEntity.getHeight()) && ObjectUtil.isNotNull(parcelGroupEntity.getWidth())
                        && ObjectUtil.isNotNull(parcelGroupEntity.getLength())) {
                    BigDecimal volume = parcelGroupEntity.getWidth().multiply(parcelGroupEntity.getLength())
                            .multiply(parcelGroupEntity.getHeight()).divide(NumberConstants.DECIMAL_ONE_BILLION);
                    parcelGroupEntity.setVolume(volume.toPlainString());
                }
                packingParcelGroupEntities.add(parcelGroupEntity);
                // 组装产品关联信息
                if (CollUtil.isNotEmpty(parcelGroup.getRelations())) {
                    relationMap.put(parcelGroupId, parcelGroup.getRelations());
                }
            }

            // 构建新数据
            Set<Long> parcelGroupIds = relationMap.keySet();
            List<WmsDeclarationDocumentsParcelGroupRelation> relationList = new ArrayList<>();
            for (Long parcelGroupId : parcelGroupIds) {
                List<WmsDeclarationDocumentUpdateParcelGroupRelation> productParcelRelations = relationMap.get(parcelGroupId);
                for (WmsDeclarationDocumentUpdateParcelGroupRelation productParcelRelation : productParcelRelations) {
                    WmsDeclarationDocumentsParcelGroupRelation entity = new WmsDeclarationDocumentsParcelGroupRelation();
                    entity.setDocumentProductId(productParcelRelation.getDocumentProductId());
                    entity.setParcelGroupId(parcelGroupId);
                    entity.setPdId(productParcelRelation.getPdId());
                    entity.setPackingNum(productParcelRelation.getPackingNum());
                    entity.setInitNum(productParcelRelation.getInitNum());
                    entity.setCustomsCode(productParcelRelation.getCustomsCode());
                    entity.setPdNetWeight(productParcelRelation.getPdNetWeight());
                    relationList.add(entity);
                }
            }
            saveBatch(packingParcelGroupEntities);
            documentsParcelGroupRelationService.saveBatch(relationList);
        }
    }

    public void deleteWithDocumentIds(List<Long> idList) {
       // 查询关联信息
        List<WmsDeclarationDocumentsParcelGroup> parcelGroups = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroup>()
                .in(WmsDeclarationDocumentsParcelGroup::getDocumentId, idList));
        if (CollUtil.isNotEmpty(parcelGroups)) {
            List<Long> parcelGroupIds = parcelGroups.stream().map(WmsDeclarationDocumentsParcelGroup::getParcelGroupId).toList();
            documentsParcelGroupRelationService.getBaseMapper()
                    .delete(new LambdaQueryWrapper<WmsDeclarationDocumentsParcelGroupRelation>()
                    .in(WmsDeclarationDocumentsParcelGroupRelation::getParcelGroupId, parcelGroupIds));
            baseMapper.deleteByIds(parcelGroupIds);
        }



    }
}
