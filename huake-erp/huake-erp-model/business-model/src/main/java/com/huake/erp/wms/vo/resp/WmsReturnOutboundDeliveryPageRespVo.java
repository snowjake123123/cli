package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 退货出库单分页数据返回
 *
 * @author heyangyang
 * @since 2025-08-06
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsReturnOutboundDeliveryPageRespVo对象", description = "退货出库单分页数据返回")
public class WmsReturnOutboundDeliveryPageRespVo extends WmsReturnOutboundDelivery implements Serializable {

    @Serial
    private static final long serialVersionUID = -2809713884282063010L;

    @ApiModelProperty(value = "创建人")
    private String createName;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

}
