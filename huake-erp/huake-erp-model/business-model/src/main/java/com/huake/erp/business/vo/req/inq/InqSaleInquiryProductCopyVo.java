package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 销售询价单产品复制类
 *
 * @author heyangyang
 * @since 2026-08-04
 */

@Getter
@Setter
public class InqSaleInquiryProductCopyVo implements Serializable {

    @ApiModelProperty("销售询价单ID")
    @NotNull(message = "{NotNull.InqSaleInquiryProductCopyVo.inquiryId}")
    private Long inquiryId;

    @ApiModelProperty("销售询价单产品ID集合")
    @Size(min = 1, message = "{Size.InqSaleInquiryProductCopyVo.inquiryProductIdList}")
    private List<Long> inquiryProductIdList;


}
