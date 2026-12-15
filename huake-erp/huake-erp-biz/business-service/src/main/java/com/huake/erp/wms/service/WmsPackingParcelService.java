package com.huake.erp.wms.service;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsPackingParcelMapper;
import com.huake.erp.wms.entity.WmsPackingParcel;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 拣配包装单包裹信息表(BizFactoryInvoicePackingParcel)表服务实现类
 *
 * @author jiangzc
 * @since 2023-05-05
 */

@Service
public class WmsPackingParcelService extends ServiceImpl<WmsPackingParcelMapper, WmsPackingParcel> {

    public void deleteParcelsByGroupIds(List<Long> groupIds) {
        baseMapper.delete(new LambdaQueryWrapper<WmsPackingParcel>().in(WmsPackingParcel::getParcelGroupId, groupIds));
    }
}

