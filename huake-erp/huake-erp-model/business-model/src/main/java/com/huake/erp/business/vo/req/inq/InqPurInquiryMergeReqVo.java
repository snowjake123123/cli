package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * 采购询价合并预览及确认请求。
 *
 * @author kimi0614
 * @since 2026-10-29
 */
@Getter
@Setter
@ApiModel(description = "采购询价合并请求")
public class InqPurInquiryMergeReqVo {

    /**
     * 按合并顺序排列的迁入手动新增单，最多 100 张；仅前置校验允许为空。
     */
    @ApiModelProperty(value = "按合并顺序排列的迁入手动新增单，最多100张；前置校验时可为空")
    @Size(max = 100)
    private List<@NotNull @Positive Long> sourceInquiryIds;

    /**
     * 合并保留单。
     */
    @ApiModelProperty(value = "合并保留单")
    @NotNull
    @Positive
    private Long targetInquiryId;
}
