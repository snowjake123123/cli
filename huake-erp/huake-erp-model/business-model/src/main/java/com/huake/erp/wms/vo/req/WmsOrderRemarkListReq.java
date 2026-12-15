package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;

/**
 * 单据传递备注列表查询
 *
 * @author zhangfan
 * @since 2024-04-16
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsOrderRemarkListReq", description = "单据传递备注列表查询 VO")
public class WmsOrderRemarkListReq {

    @Serial
    private static final long serialVersionUID = 4336878839747480663L;

    @ApiModelProperty(value = "单据id")
    private Long orderId;

    @ApiModelProperty(value = "单据类型")
    private Integer orderType;

}


