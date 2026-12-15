package com.huake.erp.wms.service;

import com.huake.erp.business.vo.resp.BizFactoryInvoiceVo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 发票单据审批空值风险回归测试。
 *
 * @author kimi0614
 * @since 2026-08-01
 */
class WmsInvoiceApproveServiceTest {

    /**
     * 复印份数默认为 null，直接参与算术运算会拆箱抛 NPE；
     * 调用方必须先判空再运算。
     */
    @Test
    void parcelGroupCopyNumIsNullByDefaultAndBreaksUnboxingArithmetic() {
        BizFactoryInvoiceVo invoice = new BizFactoryInvoiceVo();

        assertThatThrownBy(() -> BigDecimal.ONE.multiply(BigDecimal.valueOf(invoice.getParcelGroupCopyNum())))
                .isInstanceOf(NullPointerException.class);
    }
}
