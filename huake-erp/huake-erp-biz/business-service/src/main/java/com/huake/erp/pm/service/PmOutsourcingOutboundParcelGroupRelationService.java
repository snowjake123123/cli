package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingOutboundParcelGroupRelationMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutboundParcelGroupRelation;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcelGroupRelation;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 委外出库单产品与包裹组关联表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Service
public class PmOutsourcingOutboundParcelGroupRelationService extends ServiceImpl<PmOutsourcingOutboundParcelGroupRelationMapper, PmOutsourcingOutboundParcelGroupRelation> {

    @Resource
    private PmOutsourcingPackingParcelGroupRelationService pmOutsourcingPackingParcelGroupRelationService;

    /**
     * 根据包裹组id查询产品与包裹组关系
     *
     * @param parcelGroupIdList 包裹组id
     * @return 产品与包裹组关系
     */
    public List<PmOutsourcingOutboundParcelGroupRelation> getParcelGroupRelationByParcelGroupId(List<Long> parcelGroupIdList) {
        if (CollUtil.isEmpty(parcelGroupIdList)) {
            return Lists.newArrayList();
        }
        List<PmOutsourcingOutboundParcelGroupRelation> insertBatch = Lists.newArrayList();
        List<PmOutsourcingPackingParcelGroupRelation> packingParcelGroupRelations = pmOutsourcingPackingParcelGroupRelationService.getByGroupId(parcelGroupIdList);
        for (PmOutsourcingPackingParcelGroupRelation packingParcelGroupRelation : packingParcelGroupRelations) {
            PmOutsourcingOutboundParcelGroupRelation parcelGroupRelation = new PmOutsourcingOutboundParcelGroupRelation();
            parcelGroupRelation.setParcelGroupId(packingParcelGroupRelation.getParcelGroupId());
            parcelGroupRelation.setMaterialId(packingParcelGroupRelation.getPackingMaterialId());
            parcelGroupRelation.setPackingNum(packingParcelGroupRelation.getPackingNum());
            insertBatch.add(parcelGroupRelation);
        }
        return insertBatch;
    }

    /**
     * 批量插入
     *
     * @param parcelGroupRelationList 产品与包裹组关联关系
     */
    public void insertBatch(List<PmOutsourcingOutboundParcelGroupRelation> parcelGroupRelationList) {
        if (CollUtil.isEmpty(parcelGroupRelationList)) {
            return;
        }
        baseMapper.insertBatchSomeColumn(parcelGroupRelationList);

    }

    /**
     * 根据包裹组id删除
     *
     * @param parcelGroupIdList 仓库id
     */
    public void deleteByGroupId(List<Long> parcelGroupIdList) {
        if (CollUtil.isEmpty(parcelGroupIdList)) {
            return;
        }
        LambdaQueryWrapper<PmOutsourcingOutboundParcelGroupRelation> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOutboundParcelGroupRelation>()
                .in(PmOutsourcingOutboundParcelGroupRelation::getParcelGroupId, parcelGroupIdList);
        remove(queryWrapper);
    }
}
