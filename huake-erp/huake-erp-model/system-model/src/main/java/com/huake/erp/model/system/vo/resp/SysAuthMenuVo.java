package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 角色授权范围内菜单
 *
 * @author xiaokang
 * @since 2023-12-11
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SysAuthMenuVo", description = "角色授权范围内菜单VO对象")
public class SysAuthMenuVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5338184914879710320L;

    @ApiModelProperty("菜单ID")
    private Long menuId;

    @ApiModelProperty("授权类型 0-角色授权 1-自定义用户授权")
    private Integer authType;


}
