package com.huake.erp.wms.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-01-27
 */
@Getter
@Setter
public class WmsRealTimeWarningRuleVO implements Serializable {

    /**
     * 规则ID
     */
    private Long id;

    /**
     * 规则名称
     */
    private String ruleName;

    /**
     * 预警仓库IDs（逗号分隔）
     */
    private String warningWarehouseIds;

    /**
     * 通知人IDs（逗号分隔）
     */
    private String notifyUserIds;

    /**
     * 通知方式（1-邮件，2-消息）
     */
    private String notifyWay;

    /**
     * 最大预警库存阈值
     */
    private BigDecimal maxWarningStock;

    /**
     * 最小预警库存阈值
     */
    private BigDecimal minWarningStock;

    private Long pdId;
}
