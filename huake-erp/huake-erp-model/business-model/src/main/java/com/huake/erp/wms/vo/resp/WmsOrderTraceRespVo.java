package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsOrderTrace;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2025-06-10
 */
@Getter
@Setter
public class WmsOrderTraceRespVo extends WmsOrderTrace {

    private Long originOrderId;
}
