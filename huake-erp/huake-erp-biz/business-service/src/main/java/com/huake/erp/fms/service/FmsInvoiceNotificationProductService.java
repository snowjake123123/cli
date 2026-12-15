package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsInvoiceNotificationProductMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotificationProduct;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelate;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 开票通知单产品信息表(FmsInvoiceNotificationProduct)表服务实现类
 *
 * @author kimi
 * @since 2023-06-12
 */
@Service
@Slf4j
@Deprecated
public class FmsInvoiceNotificationProductService extends ServiceImpl<FmsInvoiceNotificationProductMapper, FmsInvoiceNotificationProduct> {
    /**
     * 批量新增
     *
     * @param products  关联产品
     * @param invoiceId 通知单id
     * @param relateMap 关联订单信息
     */
    public void insertBatch(List<FmsInvoiceNotificationProduct> products, Long invoiceId,
                            Map<Long, FmsInvoiceNotificationRelate> relateMap) {
        log.info("insert pds of invoiceId : {}, pds : {}", invoiceId, products);
        SecurityUserInfo user = SecurityUtil.getUser();

        if (CollUtil.isNotEmpty(products)) {
            for (FmsInvoiceNotificationProduct p : products) {
                FmsInvoiceNotificationRelate relate = relateMap.get(p.getRelateOrderId());
                if (Objects.isNull(relate)) {
                    throw new ServiceException(FmsErrorCode.PRODUCT_ERROR);
                }

                p.setPdInfoId(IdWorker.getId());
                p.setInvoiceId(invoiceId);
                p.setId(relate.getId());
                p.setTenantId(user.getTenantId());
                p.setFactoryNum(relate.getFactoryNum());
                if (Objects.nonNull(p.getTaxRate())) {
                    //金额=价税合计 /(1+税率)
                    BigDecimal orderPrice =
                            p.getPriceTax().divide(BigDecimal.ONE
                                            .add(p.getTaxRate()
                                                    .divide(NumberConstants.DECIMAL_ONE_HUNDRED,
                                                            NumberConstants.SEVEN, RoundingMode.DOWN)),
                                    NumberConstants.SEVEN, RoundingMode.DOWN);
                    p.setOrderPrice(settingAmountFormat(orderPrice));
                    //开票单价= 价税合计/ (1+税率)/开票数量   如果开票数量为0，则不进行计算，单价也设置为0
                    if (p.getInvoiceNum().intValue() == NumberConstants.ZERO) {
                        p.setInvoiceUnitPrice(BigDecimal.ZERO);
                    } else {
                        BigDecimal invoiceUnitPrice = p.getPriceTax()
                                .divide(BigDecimal.ONE.add(p.getTaxRate()
                                                .divide(NumberConstants.DECIMAL_ONE_HUNDRED,
                                                        NumberConstants.SEVEN, RoundingMode.DOWN)),
                                        NumberConstants.SEVEN, RoundingMode.DOWN)
                                .divide(p.getInvoiceNum(), NumberConstants.SEVEN, RoundingMode.DOWN);
                        p.setInvoiceUnitPrice(settingAmountFormat(invoiceUnitPrice));
                    }
                    // 税额=[价税合计 /(1+税率) ] x税率
                    BigDecimal taxAmount = p.getPriceTax().divide(BigDecimal.ONE.add(p.getTaxRate()
                                            .divide(NumberConstants.DECIMAL_ONE_HUNDRED,
                                                    NumberConstants.SEVEN, RoundingMode.DOWN)),
                                    NumberConstants.SEVEN, RoundingMode.DOWN)
                            .multiply(p.getTaxRate().divide(NumberConstants.DECIMAL_ONE_HUNDRED,
                                    NumberConstants.SEVEN, RoundingMode.DOWN));
                    p.setTaxAmount(settingAmountFormat(taxAmount));
                }
            }
            baseMapper.insertBatch(products);
        }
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
     * @param invoiceId 开票申请单id
     * @return 查询结果
     */
    public List<FmsInvoiceNotificationProduct> getListByInvoiceId(Long invoiceId) {
        return baseMapper.getListByInvoiceId(invoiceId);
    }
}
