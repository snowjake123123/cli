package com.huake.erp.business.vo.resp.sale;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2026-06-04
 */
@Getter
@Setter
public class SaleOrderProductVO {

    /**
     * 订单ID（内贸/外销通用）
     */
    private Long orderId;

    /**
     * 产品ID
     */
    private Long pdId;

    /**
     * 产品编码
     */
    private String pdCode;

    /**
     * 订购数量
     */
    private BigDecimal orderNum;

    /**
     * 赠送数量
     */
    private BigDecimal giveawayCount;

    /**
     * 来源单据ID
     */
    private Long sourceBillId;

    /**
     * 来源单据类型 12-内贸 13-外销
     */
    private Integer sourceBillType;

    /**
     * 来源单据日期
     */
    private Date sourceBillDate;
}
