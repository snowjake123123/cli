package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysWarehousePosition;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 仓位数据返回
 *
 * @author kimi
 * @since 2024-04-03
 **/
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class SysWarehousePositionDetailRespVo extends SysWarehousePosition {

    private static final long serialVersionUID = -4439461967101130583L;

    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @ApiModelProperty("仓库名称")
    private String warehouseName;

    @ApiModelProperty("区域id")
    private Long warehouseAreaId;

    @ApiModelProperty("区域名称")
    private String areaName;

    @ApiModelProperty("货架id")
    private Long warehouseShelfId;

    @ApiModelProperty("货架名称")
    private String shelfName;

    @ApiModelProperty(value = "货架层数")
    private Integer layer;

}
