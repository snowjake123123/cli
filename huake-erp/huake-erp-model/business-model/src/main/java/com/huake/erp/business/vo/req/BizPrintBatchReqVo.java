package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 联排批量打印入参
 *
 * @author kimi
 * @since 2024-06-13
 **/
@Setter
@Getter
public class BizPrintBatchReqVo {
    @ApiModelProperty("模板id")
    @NotNull(message = "{NotNull.BizPrintBatchReqVo.templateId}")
    private Long templateId;

    @ApiModelProperty("单据id")
    @NotEmpty(message = "{NotEmpty.BizPrintBatchReqVo.orderIds}")
    private List<Long> orderIds;

    @ApiModelProperty("单据编码")
    private List<String> orderCodes;

    @ApiModelProperty("版本号（按版本打印时传入，为空则取当前数据）,例如：V1")
    private String versionStr;
}
