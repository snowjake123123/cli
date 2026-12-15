package com.huake.erp.pm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author heyangyang
 * @since 2025-08-26
 */

@Getter
@Setter
public class PmOutsourcingOutboundParcelGroupRelationRespVo implements Serializable {

    @ApiModelProperty("包裹内产品id")
    private Long materialId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("打包数量")
    private BigDecimal packingNum;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

}
