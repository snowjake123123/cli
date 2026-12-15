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
 * @date 2024-10-15
 * @desc 销售订单及订单产品信息
 */
@Data
public class SaleOrderPdInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4342061438807847896L;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 客户ID
     */
    private Long customerId;

    /**
     * 订单日期
     */
    private Date orderDate;

    /**
     * 订单币别
     */
    private String currencyType;

    /**
     * 订单产品ID
     */
    private Long orderProductId;

    /**
     * 产品ID
     */
    private Long pdId;

    /**
     * 产品编码
     */
    private String pdCode;

    /**
     * 产品中文名称
     */
    private String pdCnName;

    /**
     * 产品中文型号
     */
    private String pdCnModel;

    /**
     * 产品中文规格
     */
    private String specsCnName;

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌中文名称
     */
    private String brandNameCn;

    /**
     * 数量
     */
    private BigDecimal quantity;

    /**
     * 赠品数量
     */
    private BigDecimal giveawayCount;

    /**
     * 订单金额
     */
    private BigDecimal orderAmount;
    /**
     * 本位币总金额
     */
    private BigDecimal baseCurrencyAmount;

    public String getCurrencyNameDate() {
        if (currencyType == null || orderDate == null) {
            return StringUtils.EMPTY;
        }
        return String.join(StrPool.DASHED, currencyType, DateUtil.format(orderDate, DatePattern.NORM_DATE_PATTERN));
    }
}
