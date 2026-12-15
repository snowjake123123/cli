package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

import lombok.Getter;
import lombok.Setter;

/**
 * 新增手动新增单空普通产品卡请求。
 *
 * @author kimi0614
 * @since 2026-10-28
 */
@Getter
@Setter
@ApiModel(description = "新增手动新增单空普通产品卡请求")
public class InqPurInquiryPersonalProductCreateReqVo {

    /**
     * 已保存的手动新增采购询价单主键，source必须为3。
     */
    @ApiModelProperty(value = "手动新增单主键")
    @NotNull
    @Positive
    private Long inquiryId;

}
