package com.huake.erp.pm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 委外订单详情
 *
 * @author heyangyang
 * @since 2025-08-07
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingOrderDetailRespVo对象", description = "委外订单详情")
public class PmOutsourcingOrderDetailRespVo extends PmOutsourcingOrder implements Serializable {

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;

    @ApiModelProperty(value = "创建人")
    private String createName;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

}
