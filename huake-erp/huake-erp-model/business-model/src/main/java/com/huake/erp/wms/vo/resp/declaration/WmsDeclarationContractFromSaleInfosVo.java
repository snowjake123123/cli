package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2024-03-06
 */

@Setter
@Getter
@ApiModel("首次从销售订单获取到的合同信息")
public class WmsDeclarationContractFromSaleInfosVo {

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("销售公司")
    private String orgName;

    @ApiModelProperty("结算方式")
    private String settlementMethodName;

    @ApiModelProperty("贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CFR 10:CIF")
    private Integer tradeTerm;

    @ApiModelProperty("订单条款id")
    private Long clauseId;

    @ApiModelProperty("订单条款名称")
    private String clauseName;

    @ApiModelProperty("条款内容")
    private String clauseContent;

}
