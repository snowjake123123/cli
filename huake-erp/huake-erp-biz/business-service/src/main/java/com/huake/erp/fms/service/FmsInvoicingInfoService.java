package com.huake.erp.fms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.fms.dao.FmsInvoicingInfoMapper;
import com.huake.erp.fms.entity.FmsInvoicingInfo;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 开票信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Service
public class FmsInvoicingInfoService extends ServiceImpl<FmsInvoicingInfoMapper, FmsInvoicingInfo> {

    /**
     * 新增开票信息
     *
     * @param applicationId 开票申请id
     * @param info          开票信息
     */
    public void insert(Long applicationId, FmsInvoicingInfo info) {
        if (Objects.isNull(info)) {
            return;
        }

        info.setApplicationId(applicationId);
        save(info);
    }

    /**
     * 根据开票申请获取开票信息
     *
     * @param applicationId 开票申请主键id
     * @return 开票信息
     */
    public FmsInvoicingInfo getFmsInvoicingInfoByApplication(Long applicationId) {
        LambdaQueryWrapper<FmsInvoicingInfo> queryWrapper = new LambdaQueryWrapper<FmsInvoicingInfo>()
                .eq(FmsInvoicingInfo::getApplicationId, applicationId);

        FmsInvoicingInfo info = getOne(queryWrapper);
        return Objects.isNull(info) ? new FmsInvoicingInfo() : info;
    }
}
