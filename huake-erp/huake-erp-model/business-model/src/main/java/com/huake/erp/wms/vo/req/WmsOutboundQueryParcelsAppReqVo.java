package com.huake.erp.wms.vo.req;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 移动端出库单仓库仓位查询条件
 *
 * @author heyangyang
 * @since 2025-04-24
 */

@Getter
@Setter
public class WmsOutboundQueryParcelsAppReqVo implements Serializable {

    @NotNull(message = "{NotNull.WmsOutboundQueryParcelsAppReqVo.billId}")
    private Long billId;

    @NotEmpty(message = "{NotEmpty.WmsOutboundQueryParcelsAppReqVo.pdIds}")
    private List<Long> pdIds;
}
