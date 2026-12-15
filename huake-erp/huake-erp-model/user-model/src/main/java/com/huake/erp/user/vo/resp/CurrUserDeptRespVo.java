package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录后获取当前用户部门信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-26
 */
@Getter
@Setter
@ToString
@ApiModel("登录后获取当前用户部门信息响应实体类")
public class CurrUserDeptRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 3998364533103929962L;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门编码")
    private String deptCode;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("所属组织ID")
    private Long orgId;

}
