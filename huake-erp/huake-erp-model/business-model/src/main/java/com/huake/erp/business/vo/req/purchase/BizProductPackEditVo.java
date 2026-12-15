package com.huake.erp.business.vo.req.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 修改产品包装方式
 *
 * @author heyangyang
 * @since 2026-03-05
 */

@Getter
@Setter
@ApiModel("产品信息")
public class BizProductPackEditVo implements Serializable {

    @ApiModelProperty("产品ID")
    private Long id;

    @ApiModelProperty("包装id")
    private Long pdPackageId;

}
