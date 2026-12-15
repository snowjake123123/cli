package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 组织下拉菜单vo
 *
 * @author kimi
 * @since 2023-03-23
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "SysOrganizationListVo", description = "SysOrganizationListVo 对象")
public class SysOrganizationListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6817831696345483821L;

    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 组织名称
     */
    @ApiModelProperty("组织名称")
    private String orgName;
    /**
     * 组织编号
     */
    @ApiModelProperty("组织编号")
    private String orgCode;

}
