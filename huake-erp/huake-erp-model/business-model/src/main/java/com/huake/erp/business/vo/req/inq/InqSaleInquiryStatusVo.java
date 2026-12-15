package com.huake.erp.business.vo.req.inq;


import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 参与人修改
 *
 * @author heyangyang
 * @since 2026-01-15
 */

@Getter
@Setter
public class InqSaleInquiryStatusVo extends InqSaleInquiryBaseEditVo implements Serializable {

    @ApiModelProperty("单据状态")
    @NotNull(message = "{NotNull.InqSaleInquiryStatusVo.sheetStatus}")
    private Integer sheetStatus;


}
