package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外出库单分页列表数据返回
 *
 * @author heyangyang
 * @since 2025-08-23
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingOutboundPageRespVo对象", description = "委外出库单分页列表数据返回")
public class PmOutsourcingOutboundPageRespVo extends PmOutsourcingOutbound implements Serializable {

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("协作人")
    private String cooperationName;
}
