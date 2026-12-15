package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 询价单基础信息返回
 *
 * @author heyangyang
 * @since 2026-01-12
 */

@Getter
@Setter
public class InqSaleInquiryRespVo extends InqSaleInquiry implements Serializable {


    @ApiModelProperty(value = "红旗标记（false：正常，true：红旗）")
    private Boolean redFlag;

    @ApiModelProperty(value = "参与人列表")
    private List<SysUser> participantList;

    @ApiModelProperty("产品最晚报价有效期(需要晚于报价日期才有信息)")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date productQuotationValidity;

}
