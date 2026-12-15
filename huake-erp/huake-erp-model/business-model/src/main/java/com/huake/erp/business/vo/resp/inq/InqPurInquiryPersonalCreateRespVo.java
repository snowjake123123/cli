package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 手动新增单建单结果。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "手动新增单建单结果")
public class InqPurInquiryPersonalCreateRespVo {

    /**
     * 新手动新增单标识。
     */
    @ApiModelProperty(value = "新手动新增单标识")
    private Long inquiryId;

    /**
     * 采购询价编号。
     */
    @ApiModelProperty(value = "采购询价编号")
    private String sheetCode;
}
