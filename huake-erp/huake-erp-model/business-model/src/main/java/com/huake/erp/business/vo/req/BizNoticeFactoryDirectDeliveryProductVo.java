package com.huake.erp.business.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 工厂发货单直发产品数据获取
 *
 * @author heyangyang
 * @since 2025-02-08
 */
@Getter
@Setter
public class BizNoticeFactoryDirectDeliveryProductVo implements Serializable {

    /**
     * 工厂发货单id
     */
    private Long noticeId;

    /**
     * spuId 集合
     */
    private Long pdId;

    /**
     * 销售订单id
     */
    private Long saleId;

}
