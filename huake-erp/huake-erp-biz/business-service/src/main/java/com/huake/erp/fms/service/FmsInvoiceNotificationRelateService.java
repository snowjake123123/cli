package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsInvoiceNotificationRelateMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelate;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 开票通知单产品信息表(FmsInvoiceNotificationProduct)表服务实现类
 *
 * @author kimi
 * @since 2023-06-12
 */
@Slf4j
@Service
@Deprecated
public class FmsInvoiceNotificationRelateService extends ServiceImpl<FmsInvoiceNotificationRelateMapper,
        FmsInvoiceNotificationRelate> {
    /**
     * 批量新增
     *
     * @param relateList 关联订单
     * @return 是否成功
     */
    public BaseResult<Object> insertBatch(List<FmsInvoiceNotificationRelate> relateList, Long invoiceId) {
        log.info("insert invoice notification related order, invoiceId : {}, relateList :{}", invoiceId, relateList);
        if (CollUtil.isNotEmpty(relateList)) {
            Long tenantId = SecurityUtil.getUser().getTenantId();
            relateList.forEach(r -> {
                r.setInvoiceId(invoiceId);
                r.setId(IdWorker.getId());
                r.setTenantId(tenantId);
            });
            baseMapper.insertBatch(relateList);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 根据单据id删除
     *
     * @param orderIds 单id集合
     */
    public void deleteByOrderIds(List<Long> orderIds) {
        if (CollUtil.isNotEmpty(orderIds)) {
            baseMapper.deleteByOrderIds(orderIds);
        }
    }

    /**
     * @param invoiceId 开票通知单id
     * @return 查询结果
     */
    public List<FmsInvoiceNotificationRelate> getListByInvoiceId(Long invoiceId) {
        return list(new LambdaQueryWrapper<FmsInvoiceNotificationRelate>()
                .eq(FmsInvoiceNotificationRelate::getInvoiceId, invoiceId)
                .orderByAsc(FmsInvoiceNotificationRelate::getId));
    }
}
