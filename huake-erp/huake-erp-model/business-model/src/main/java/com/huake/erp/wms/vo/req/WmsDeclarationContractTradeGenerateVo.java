package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 生成报关合同贸易信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@Getter
@Setter
@ToString
@ApiModel("生成报关合同贸易信息入参对象")
public class WmsDeclarationContractTradeGenerateVo {

    @ApiModelProperty("贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
    private Integer tradeTerm;

    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易 4:跨境电商B2B直接出口")
    private Integer formCommerce;

    @ApiModelProperty("贸易性质 0:自营出口 1: 代理出口")
    private Integer natureTrade;

    @ApiModelProperty("订单条款id")
    private Long clauseId;

    @ApiModelProperty("订单条款名称")
    private String clauseName;

    @ApiModelProperty("条款内容")
    private String clauseContent;

}
