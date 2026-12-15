package com.huake.erp.model.system.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 币别转换
 *
 * @author heyangyang
 * @since 2024-03-22
 */

@Getter
@Setter
public class CurrencyConvertReqVo implements Serializable {

    /**
     * 转换金额
     */
    private List<BigDecimal> amountList;

    /**
     * 原币名称
     */
    private String oldCurrencyName;

    /**
     * 目标币名称
     */
    private String targetCurrencyName;

    @Override
    public String toString() {
        return "CurrencyConvertReqVo{"
                + "amountList=" + amountList
                + ", oldCurrencyName='" + oldCurrencyName
                + '\''
                + ", targetCurrencyName='" + targetCurrencyName + '\''
                + '}';
    }
}
