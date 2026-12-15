package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 询价单基础信息编辑请求对象
 *
 * @author heyangyang
 * @since 2026-01-15
 */

@Getter
@Setter
public class InqSaleInquiryBaseEditVo implements Serializable {

    @ApiModelProperty("询价单id不能为空")
    @NotNull(message = "{NotNull.InqSaleInquiryBaseEditVo.inquiryId}")
    private Long inquiryId;

}
