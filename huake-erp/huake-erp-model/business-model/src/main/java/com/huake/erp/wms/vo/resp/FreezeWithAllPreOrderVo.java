package com.huake.erp.wms.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 获取所有产品、直发、非直发的产品数量
 *
 * @author heyangyang
 * @since 2025-04-03
 */
@Getter
@Setter
public class FreezeWithAllPreOrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7575428964344956367L;

    /**
     * 备货总数
     */
    private BigDecimal freezeCount;

    /**
     * 备货直发数量
     */
    private BigDecimal freezeDirectDeliveryNum;

    /**
     * 备货非直发数量
     */
    private BigDecimal freezeNonDirectDeliveryNum;

}
