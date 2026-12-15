package com.huake.erp.bo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

@ApiModel("线索操作权限vo")
@Setter
@Getter
@ToString(callSuper = true)
public class BoClueRoleDataPermissionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 线索id
     */
    @ApiModelProperty("线索id")
    private Long clueId;

    /**
     * 校验的人员类型 ：1：线索创建人 2：线索负责人
     */
    @ApiModelProperty("校验的人员类型 ：1：线索创建人 2：线索负责人")
    private Integer userType;
}
