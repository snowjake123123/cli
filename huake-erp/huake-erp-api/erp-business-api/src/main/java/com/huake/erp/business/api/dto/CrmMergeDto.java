package com.huake.erp.business.api.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 客户合并处理类
 *
 * @author heyangyang
 * @since 2026-07-16
 */

@Getter
@Setter
@Builder
public class CrmMergeDto implements Serializable {

    @ApiModelProperty("被合并客户")
    private Long mergeCustomerId;

    @ApiModelProperty("保留客户")
    private Long retainCustomerId;

    @ApiModelProperty("组织id")
    private Long orgId;

}
