package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 仓库信息表(sys_warehouse)请求视图类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-23
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysWarehouseReqVo", description = "SysWarehouseReqVo对象")
public class SysWarehouseReqVo extends PageVO {

    private static final long serialVersionUID = -5170394303297078403L;

    /**
     * 仓库状态 0启用1禁用
     */
    @ApiModelProperty("仓库状态 0启用1禁用")
    private String warehouseStatus;
    
    @ApiModelProperty("仓位管理 0启用1禁用")
    private Integer positionManagement;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

}
