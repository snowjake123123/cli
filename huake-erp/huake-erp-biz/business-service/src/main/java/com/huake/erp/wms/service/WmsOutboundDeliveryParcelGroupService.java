package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsOutboundDeliveryParcelGroupMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryParcelGroup;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 出库单包裹组信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Service
public class WmsOutboundDeliveryParcelGroupService extends ServiceImpl<WmsOutboundDeliveryParcelGroupMapper, WmsOutboundDeliveryParcelGroup>
        implements IService<WmsOutboundDeliveryParcelGroup> {

    @Resource
    private WmsOutboundDeliveryParcelService wmsOutboundDeliveryParcelService;

    public void deleteByParcelGroupIds(List<Long> parcelGroupIds) {
        if (CollUtil.isNotEmpty(parcelGroupIds)) {
            // 删除包裹信息
            wmsOutboundDeliveryParcelService.deleteByParcelGroupIds(parcelGroupIds);
            // 删除包裹组信息
            baseMapper.delete(new LambdaQueryWrapper<WmsOutboundDeliveryParcelGroup>().in(WmsOutboundDeliveryParcelGroup::getParcelGroupId, parcelGroupIds));
        }
    }
}
