package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingPackingParcelGroupMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcel;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcelGroup;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingParcelGroupUpsertVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-23
 */
@Service
public class PmOutsourcingPackingParcelGroupService extends ServiceImpl<PmOutsourcingPackingParcelGroupMapper, PmOutsourcingPackingParcelGroup>
        implements IService<PmOutsourcingPackingParcelGroup> {

    @Resource
    private PmOutsourcingPackingParcelService outsourcingPackingParcelService;

    @Resource
    private PmOutsourcingPackingParcelGroupRelationService outsourcingPackingParcelGroupRelationService;

    @Transactional(rollbackFor = Exception.class)
    public void resetParcelGroupAndParcel(Long orderId,
                                          List<PmOutsourcingPackingParcelGroup> packingParcelGroups,
                                          List<PmOutsourcingPackingParcel> packingParcels) {
        List<PmOutsourcingPackingParcelGroup> parcelGroups = baseMapper.selectList(new LambdaQueryWrapper<PmOutsourcingPackingParcelGroup>()
                .eq(PmOutsourcingPackingParcelGroup::getPackingId, orderId));
        if (CollUtil.isNotEmpty(parcelGroups)) {
            List<Long> parcelGroupIds = parcelGroups.stream().map(PmOutsourcingPackingParcelGroup::getParcelGroupId).toList();
            // 删除关联包装信息
            outsourcingPackingParcelService.deleteParcelsByGroupIds(parcelGroupIds);

            // 删除历史包装信息
            baseMapper.deleteByIds(parcelGroups);
        }

        //新增包装信息
        saveBatch(packingParcelGroups);
        // 新增包裹信息
        outsourcingPackingParcelService.saveBatch(packingParcels);
    }

    public List<PmOutsourcingPackingParcelGroupUpsertVo> getParcelGroupsByPackingId(Long orderId) {
        return baseMapper.getParcelGroupsByPackingId(orderId);
    }

    public void deleteAllParcelAndParcelGroupByOrderIds(List<Long> ids) {
        List<PmOutsourcingPackingParcelGroup> parcelGroups = baseMapper.selectList(new LambdaQueryWrapper<PmOutsourcingPackingParcelGroup>()
                .in(PmOutsourcingPackingParcelGroup::getPackingId, ids));
        if (CollUtil.isNotEmpty(parcelGroups)) {
            List<Long> parcelGroupIds = parcelGroups.stream().map(PmOutsourcingPackingParcelGroup::getParcelGroupId).toList();

            List<PmOutsourcingPackingParcel> parcels = outsourcingPackingParcelService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<PmOutsourcingPackingParcel>()
                            .in(PmOutsourcingPackingParcel::getParcelGroupId, parcelGroupIds));
            if (CollUtil.isNotEmpty(parcels)) {
                List<Long> parcelIds = parcels.stream().map(PmOutsourcingPackingParcel::getParcelId).toList();
                outsourcingPackingParcelGroupRelationService.deleteRelationByParcelIds(parcelIds);
            }
            outsourcingPackingParcelService.deleteParcelsByGroupIds(parcelGroupIds);
            baseMapper.deleteByIds(parcelGroupIds);
        }
    }
}
