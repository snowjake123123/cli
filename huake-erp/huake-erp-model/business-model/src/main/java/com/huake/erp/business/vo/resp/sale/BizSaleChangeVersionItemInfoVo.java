package com.huake.erp.business.vo.resp.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 销售变更单版本条目信息
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Getter
@Setter
@ApiModel("销售变更单版本对比-版本条目信息")
public class BizSaleChangeVersionItemInfoVo implements Serializable {

    @ApiModelProperty("版本信息，如：V1")
    private String version;

    @ApiModelProperty("变更单id")
    private Long changeId;

    @ApiModelProperty("变更日期")
    private String changeDate;
}
