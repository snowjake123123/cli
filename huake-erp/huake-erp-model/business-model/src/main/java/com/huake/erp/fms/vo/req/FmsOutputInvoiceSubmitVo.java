package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;

/**
 * 提交销项发票入参对象
 *
 * @author jiangzc
 * @since 2023-06-16
 */
@Getter
@Setter
@ToString
@ApiModel("提交销项发票入参对象")
public class FmsOutputInvoiceSubmitVo {

    @ApiModelProperty("流程id")
    private Long instanceId;

    @ApiModelProperty("修改信息")
    @Valid
    private FmsOutputInvoiceUpdateVo updateVo;

}
