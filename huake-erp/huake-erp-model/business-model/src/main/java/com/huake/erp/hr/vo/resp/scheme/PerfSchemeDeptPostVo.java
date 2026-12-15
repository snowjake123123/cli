package com.huake.erp.hr.vo.resp.scheme;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-22
 */
@Getter
@Setter
@ToString
@ApiModel("列表查看被考核人数据响应实体类")
public class PerfSchemeDeptPostVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1219157335764873922L;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("岗位id")
    private Long postId;

}
