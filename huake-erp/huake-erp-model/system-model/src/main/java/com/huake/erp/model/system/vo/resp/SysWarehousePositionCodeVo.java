package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 订单获取返回仓位信息
 *
 * @author heyangyang
 * @since 2023-04-12
 */

@Setter
@Getter
@ToString
@ApiModel(value = "SysWarehousePositionCodeVo", description = "SysWarehousePositionCodeVo对象")
public class SysWarehousePositionCodeVo implements Serializable {

    /**
     * 仓位编码
     */
    @ApiModelProperty("仓位编码")
    private String positionCode;

    /**
     * 仓位id
     */
    @ApiModelProperty("仓位id")
    private Long id;

    /**
     * 仓位数量(前端使用，后端无意义)
     */
    @ApiModelProperty("仓位数量(前端使用，后端无意义)")
    private Integer num;
}
