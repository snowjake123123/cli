package com.huake.erp.business.vo.resp.trace;

import com.huake.erp.business.entity.BizOrderChangeRecord;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 采购订单操作记录
 *
 * @author xiaokang
 * @since 2025-01-20
 */
@Getter
@Setter
@ToString
public class BizPurchaseTraceRecordVo {

    @ApiModelProperty("采购订单操作记录")
    private List<BizOrderChangeRecord> recordList;

}
