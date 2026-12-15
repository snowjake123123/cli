package com.huake.erp.business.vo.resp.report;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

import java.io.Serializable;
import java.util.Date;

/**
 * 批量数据获取
 *
 * @author heyangyang
 * @since 2024-11-04
 */
@Getter
@Setter
public class BizBatchCurrencySubmitVo implements Serializable {

    /**
     * 订单编号
     */
    @ApiModelProperty(value = "订单编号")
    private String code;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    /**
     * 提交时间
     */
    @ApiModelProperty(value = "提交时间")
    private Date submitDate;

    /**
     * 获取币别和汇率
     *
     * @return 币别和汇率
     */
    public String getCurrencyNameDate() {
        if (currencyName == null || submitDate == null) {
            return StringUtils.EMPTY;
        }
        return String.join(StrPool.DASHED, currencyName, DateUtil.format(submitDate, DatePattern.NORM_DATE_PATTERN));
    }

}
