package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.pm.dao.PmOutsourcingPackingParcelMapper;
import com.huake.erp.pm.entity.PmOutsourcingPackingParcel;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-23
 */
@Service
public class PmOutsourcingPackingParcelService extends ServiceImpl<PmOutsourcingPackingParcelMapper, PmOutsourcingPackingParcel>
        implements IService<PmOutsourcingPackingParcel> {
    public void deleteParcelsByGroupIds(List<Long> parcelGroupIds) {
        baseMapper.delete(new LambdaQueryWrapper<PmOutsourcingPackingParcel>().in(PmOutsourcingPackingParcel::getParcelGroupId, parcelGroupIds));
    }

    /**
     * 根据包裹组id获取包裹
     *
     * @param groupIdList 包裹组集合
     * @return 包裹
     */
    public List<PmOutsourcingPackingParcel> getParcelByGroupId(List<Long> groupIdList) {
        if (CollUtil.isEmpty(groupIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<PmOutsourcingPackingParcel>().in(PmOutsourcingPackingParcel::getParcelGroupId, groupIdList));
    }
}
