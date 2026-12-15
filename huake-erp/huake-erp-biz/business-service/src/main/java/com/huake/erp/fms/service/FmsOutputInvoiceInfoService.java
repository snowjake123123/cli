package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsOutputInvoiceInfoMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceInfo;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 销项发票 发票信息(FmsOutputInvoiceInfo)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-15
 */

@Service
public class FmsOutputInvoiceInfoService extends ServiceImpl<FmsOutputInvoiceInfoMapper, FmsOutputInvoiceInfo> {


    public void physicalDelInvoiceInfos(List<Long> delIds) {
        baseMapper.physicalDelInvoiceInfos(delIds);
    }
}
