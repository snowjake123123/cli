package com.huake.erp.wms.vo.resp.trace;

import com.huake.erp.wms.entity.WmsEntryProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 源订单对应的入库产品vo
 *
 * @author xiaokang
 * @since 2025-02-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WmsEntryProductSourceOrderVo extends WmsEntryProduct {

    @Serial
    private static final long serialVersionUID = -2841907303925312864L;

    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceBillId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceBillCode;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    public String groupSourceBillSkuPd() {
        return "" + sourceBillId + super.getSkuPdId();
    }

}
