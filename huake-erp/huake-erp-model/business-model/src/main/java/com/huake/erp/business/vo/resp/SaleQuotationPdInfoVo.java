package com.huake.erp.business.vo.resp;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author huixiao.song
 * @date 2024-10-16
 * @desc 销售报价单及订单产品信息
 */
@Data
public class SaleQuotationPdInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4536463691702124343L;

    /**
     * 报价单ID
     */
    private Long quotationId;

    /**
     * 客户ID
     */
    private Long customerId;

    /**
     * 订单产品ID
     */
    private Long orderProductId;

    /**
     * 产品ID
     */
    private Long pdId;

    /**
     * 数量
     */
    private BigDecimal quantity;
    /**
     * 订单币别
     */
    private String currency;
    /**
     * 订单金额
     */
    private BigDecimal orderPrice;

    /**
     * 订单日期
     */
    private Date sheetTime;

    /**
     * 获取币别和汇率
     *
     * @return 币别和汇率
     */
    public String getCurrencyNameDate() {
        if (currency == null || sheetTime == null) {
            return StringUtils.EMPTY;
        }
        return String.join(StrPool.DASHED, currency, DateUtil.format(sheetTime, DatePattern.NORM_DATE_PATTERN));
    }

}
