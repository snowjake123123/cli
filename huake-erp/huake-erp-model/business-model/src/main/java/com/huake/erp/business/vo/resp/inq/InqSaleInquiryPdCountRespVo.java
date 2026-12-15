package com.huake.erp.business.vo.resp.inq;

import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 询价单位
 *
 * @author heyangyang
 * @since 2026-01-16
 */

@Getter
@Setter
@ApiModel(value = "InqSaleInquiryPdCountRespVo", description = "询价单位")
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class InqSaleInquiryPdCountRespVo extends InqSaleInquiryPdCount implements Serializable {

    @ApiModelProperty(value = "单位")
    private String meterUnitName;

}
