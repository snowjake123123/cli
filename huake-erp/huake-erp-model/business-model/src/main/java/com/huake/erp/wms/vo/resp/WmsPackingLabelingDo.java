package com.huake.erp.wms.vo.resp;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-03-30
 */

@Setter
@Getter
@ToString
public class WmsPackingLabelingDo implements Serializable {


    @Serial
    private static final long serialVersionUID = -4068737760056289394L;
    private String pdId;

    private String pdName;

    private Long saleOrderId;

    private Integer saleOrderType;

    private String saleOrderCode;

    private BigDecimal packingNum;

    private Long parcelGroupId;

    private String parcelGroupCode;

    private Long packingId;

    private String billCode;

    private String packingCreateName;

}
