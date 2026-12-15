package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.entity.SysWarehousePosition;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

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
public class SysWarehousePositionRespVo extends SysWarehousePosition {

    private static final long serialVersionUID = -4439461967101130583L;

    /**
     * 仓库名称
     */
    private String warehouseName;

    @ApiModelProperty("区域名称")
    private String warehouseAreaName;

    @ApiModelProperty("货架名称")
    private String warehouseShelfName;

    /**
     * 创建人
     */
    private String createUser;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date createTime;

}
