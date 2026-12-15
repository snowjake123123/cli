package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 出库单据状态
 *
 * @author xiaokang
 * @since 2023-05-05
 */
@Getter
@AllArgsConstructor
public enum WmsOutboundStatusEnum {

    UN_OUTBOUND(1, "未出库"),
    ALL_OUTBOUND(3, "已出库"),
    CANCELLED(5, "已作废");

    private final Integer value;

    private final String desc;

}
