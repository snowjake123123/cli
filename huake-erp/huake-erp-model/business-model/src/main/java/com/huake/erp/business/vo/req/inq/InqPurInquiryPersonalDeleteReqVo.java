package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import java.util.List;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/**
 * 原子批量删除手动新增单。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "原子批量删除手动新增单")
public class InqPurInquiryPersonalDeleteReqVo {

    /**
     * 待检查或删除的手动新增单主键，最多一百张。
     */
    @ApiModelProperty(value = "手动新增单主键，最多一百张")
    @NotEmpty
    @Size(max = 100)
    private List<@NotNull @Positive Long> inquiryIds;
}
