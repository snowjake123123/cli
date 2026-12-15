package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 报关合同制单操作入参
 *
 * @author jiangzc
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("报关合同制单操作入参")
public class WmsDeclarationContractDocumentReq {
    @ApiModelProperty("合同id")
    @NotNull(message = "{NotNull.WmsDeclarationContractDocumentReq.contractId}")
    private Long contractId;

    @ApiModelProperty("所选制单单据id")
    @NotEmpty(message = "{NotEmpty.WmsDeclarationContractDocumentReq.orderTypes}")
    private List<Integer> orderTypes;

}
