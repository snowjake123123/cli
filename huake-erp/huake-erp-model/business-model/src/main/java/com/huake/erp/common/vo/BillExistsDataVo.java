package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 单据是否存在请求实体类
 *
 * @author heyangyang
 * @since 2025-10-14
 */

@Getter
@Setter
public class BillExistsDataVo implements Serializable {

    @ApiModelProperty("单据ID")
    private Long orderId;

    @ApiModelProperty("单据类型")
    private Integer orderType;
}
