package com.huake.erp.crm.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * app端获取客户档案数据信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-23
 */
@Getter
@Setter
@ToString
@ApiModel("app端获取客户档案数据信息响应实体类")
public class EmailCrmArchivesRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2600037924823566418L;

    @ApiModelProperty("客户数量")
    private Long number;

    @ApiModelProperty("菜单id")
    private Long menuId;

    @ApiModelProperty("根菜单类型 0：私海客户，1：公海客户")
    private Integer rootMenuType;

    @ApiModelProperty("菜单名称")
    private String menuName;

    @ApiModelProperty("菜单类型")
    private Integer menuType;

}
