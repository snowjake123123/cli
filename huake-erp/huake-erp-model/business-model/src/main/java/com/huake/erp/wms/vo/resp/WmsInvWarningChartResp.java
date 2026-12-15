package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

@Setter
@Getter
@ApiModel("预警规则图表结果")
public class WmsInvWarningChartResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 8143340882156382572L;

    @ApiModelProperty("规则ID")
    private Long ruleId;

    @ApiModelProperty("规则名称")
    private String ruleName;

    @ApiModelProperty("最高预警库存")
    private BigDecimal maxWarningStock;

    @ApiModelProperty("最低预警库存")
    private BigDecimal minWarningStock;

    @ApiModelProperty("产品列表")
    private List<WmsInvWarningProductChartData> productList;
}
