package com.huake.erp.business.vo.req;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 金额批量转换
 *
 * @author heyangyang
 * @since 2024-11-04
 */
@Getter
@Setter
public class BizAmountConvertBatchVo implements Serializable {

    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    @ApiModelProperty(value = "金额")
    private BigDecimal amount;

    @ApiModelProperty("本位币金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("提交时间")
    private Date submitDate;

    /**
     * 获取币别和汇率
     *
     * @return 币别和汇率
     */
    public String getCloseCurrencyNameDate() {
        return String.join(StrPool.DASHED, currencyName, DateUtil.format(submitDate, DatePattern.NORM_DATETIME_MS_FORMAT));
    }

}
