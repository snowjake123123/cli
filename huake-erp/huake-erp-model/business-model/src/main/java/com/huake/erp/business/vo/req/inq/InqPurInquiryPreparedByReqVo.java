package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/**
 * 即时修改采购询价单制单人。
 */
@Getter
@Setter
@ApiModel(description = "即时修改采购询价单制单人")
public class InqPurInquiryPreparedByReqVo {

    @ApiModelProperty(value = "采购询价单id", required = true)
    @NotNull
    @Positive
    private Long purInquiryId;

    @ApiModelProperty(value = "制单人用户id", required = true)
    @NotNull
    @Positive
    private Long preparedBy;
}
