package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 电子报关单关联单据响应，用于前端按 ID 跳转详情。
 */
@Getter
@Setter
public class CustomsRelatedDocumentRespVo {

    @ApiModelProperty("报关单主表 ID")
    private Long declarationId;

    @ApiModelProperty("关联关系ID")
    private Long id;

    @ApiModelProperty("关联类型")
    private String relationType;

    @ApiModelProperty("关联目标单据ID")
    private Long relationId;

    @ApiModelProperty("来源业务单据ID，如销项发票业务ID、进项发票业务ID")
    private Long sourceDocumentId;

    @ApiModelProperty("关联目标单据编号")
    private String relationNo;

    @ApiModelProperty("来源销售订单ID")
    private Long sourceSalesOrderId;

    @ApiModelProperty("来源合同协议号")
    private String sourceContractNo;

    @ApiModelProperty("展示顺序")
    private Integer sortNo;
}
