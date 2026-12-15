package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import java.util.List;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/**
 * 手动新增单删除前检查。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "手动新增单删除前检查")
public class InqPurInquiryPersonalDeleteCheckReqVo {

    /**
     * 待检查单据标识，最多一百张。
     */
    @ApiModelProperty(value = "待检查单据标识，最多一百张")
    @NotEmpty
    @Size(max = 100)
    private List<Long> inquiryIds;
}
