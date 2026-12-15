package com.huake.erp.business.vo.resp.trace;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2025-03-12
 */
@Getter
@Setter
public class BizReturnInfoForSaleAfterTraceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5334751609173287793L;

    @ApiModelProperty("业务单据ID")
    private Long id;

    @ApiModelProperty("来源单据ID")
    private Long sourceBillId;

    @ApiModelProperty("来源单据类型")
    private Integer sourceBillType;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("退货数量")
    private BigDecimal returnsCount;

    @ApiModelProperty("仓库入库数量")
    private BigDecimal totalWarehouseEntryCount;

    @ApiModelProperty("是否有效")
    private Boolean isValid;
}
