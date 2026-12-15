package com.huake.erp.business.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 采购变更单版本条目信息
 * @author 杨海生
 * @since 2026-3-2
 */
@Getter
@Setter
@ApiModel("采购变更单版本对比-采购变更单版本条目信息")
public class BizPurchaseChangeVersionItemInfoVo implements Serializable {

    @ApiModelProperty("版本信息，如：V1")
    private String version;

    @ApiModelProperty("变更单id")
    private Long changeId;

    @ApiModelProperty("变更日期")
    private String changeDate;
}
