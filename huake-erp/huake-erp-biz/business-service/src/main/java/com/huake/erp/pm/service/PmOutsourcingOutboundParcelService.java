package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingOutboundParcelMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutboundParcel;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcel;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 委外出库单包裹组与包裹关联表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Service
public class PmOutsourcingOutboundParcelService extends ServiceImpl<PmOutsourcingOutboundParcelMapper, PmOutsourcingOutboundParcel> {

    @Resource
    private PmOutsourcingPackingParcelService pmOutsourcingPackingParcelService;

    /**
     * 根据委外拣配信息获取包裹组与包裹关联表
     *
     * @param groupIdList 包裹组信息
     * @return 包裹组与包裹关联表
     */
    public List<PmOutsourcingOutboundParcel> getParcelByParcelGoupId(List<Long> groupIdList) {
        List<PmOutsourcingOutboundParcel> parcelList = Lists.newArrayList();
        List<PmOutsourcingPackingParcel> parcels = pmOutsourcingPackingParcelService.getParcelByGroupId(groupIdList);
        for (PmOutsourcingPackingParcel parcel : parcels) {
            PmOutsourcingOutboundParcel outboundParcel = new PmOutsourcingOutboundParcel();
            outboundParcel.setParcelId(parcel.getParcelId());
            outboundParcel.setParcelGroupId(parcel.getParcelGroupId());
            outboundParcel.setParcelCode(parcel.getParcelCode());
            parcelList.add(outboundParcel);
        }
        return parcelList;
    }

    /**
     * 批量插入
     *
     * @param parcelList 批量插入数据
     */
    public void insertBatch(List<PmOutsourcingOutboundParcel> parcelList) {
        if (CollUtil.isEmpty(parcelList)) {
            return;
        }
        baseMapper.insertBatchSomeColumn(parcelList);
    }

    /**
     * 根据包裹组id删除
     *
     * @param parcelGroupIdList 批量删除数据
     */
    public void deleteByGroupId(List<Long> parcelGroupIdList) {
        if (CollUtil.isEmpty(parcelGroupIdList)) {
            return;
        }
        LambdaQueryWrapper<PmOutsourcingOutboundParcel> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOutboundParcel>()
                .in(PmOutsourcingOutboundParcel::getParcelGroupId, parcelGroupIdList);
        remove(queryWrapper);
    }
}
