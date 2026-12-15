package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import java.util.List;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

import lombok.Getter;
import lombok.Setter;

/**
 * 批量删除手动新增单普通产品卡请求。
 *
 * @author kimi0614
 * @since 2026-10-28
 */
@Getter
@Setter
@ApiModel(description = "批量删除手动新增单普通产品卡请求")
public class InqPurInquiryPersonalProductDeleteReqVo {

    /**
     * 已保存的手动新增采购询价单主键，source必须为3。
     */
    @ApiModelProperty(value = "手动新增单主键")
    @NotNull
    @Positive
    private Long inquiryId;

    /**
     * 本手动新增单内的普通产品卡主键，1至200个且不得重复；不是档案pdId或推荐卡主键。
     */
    @ApiModelProperty(value = "普通产品卡主键，1至200个，不得重复")
    @NotEmpty
    @Size(max = 200)
    private List<@NotNull @Positive Long> productIds;
}
