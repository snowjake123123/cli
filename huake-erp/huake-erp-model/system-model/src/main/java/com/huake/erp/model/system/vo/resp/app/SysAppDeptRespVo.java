package com.huake.erp.model.system.vo.resp.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 移动端邮件获取部门信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-18
 */
@Getter
@Setter
@ToString
@ApiModel("移动端邮件获取部门信息响应实体类")
public class SysAppDeptRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 6583550967669967199L;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("父节点id")
    private Long parentId;

    @ApiModelProperty("子节点集合")
    private List<SysAppDeptRespVo> children;

    @ApiModelProperty("当前部门下的子部门数量")
    private Integer childNum;

}
