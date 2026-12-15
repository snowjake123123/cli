package com.huake.erp.hr.vo.resp.scheme;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 列表查看被考核人数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-08
 */
@Getter
@Setter
@ToString
@ApiModel("列表查看被考核人数据响应实体类")
public class PerfSchemeExamCandidatePageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7431713690720434336L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("方案id")
    private Long schemeId;

    @ApiModelProperty("被考核人姓名")
    private String userName;

    @ApiModelProperty("被考核人英文名")
    private String userEnName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("部门名称")
    private String deptName;

}
