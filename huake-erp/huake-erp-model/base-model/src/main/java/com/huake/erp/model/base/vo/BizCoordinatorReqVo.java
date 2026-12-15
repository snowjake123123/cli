package com.huake.erp.model.base.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 协作人调整
 *
 * @author heyangyang
 * @since 2025-06-10
 */

@Getter
@Setter
public class BizCoordinatorReqVo extends UpdateBatchReqVo implements Serializable {

    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    private Long cooperationBy;
}
