package com.huake.erp.business.vo.req.inq;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 参与人修改
 *
 * @author heyangyang
 * @since 2026-01-15
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("询价人修改")
public class InqSaleInquiryInquirerVo extends InqSaleInquiryBaseEditVo implements Serializable {

    @ApiModelProperty("询价人id")
    private Long preparedBy;

    @ApiModelProperty("询价人名称")
    private String preparedName;

}
