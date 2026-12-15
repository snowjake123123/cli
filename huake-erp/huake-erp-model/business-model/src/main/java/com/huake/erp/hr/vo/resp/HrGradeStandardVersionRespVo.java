package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 通用职级标准版本历史响应结果
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@ApiModel(value = "HrGradeStandardVersionRespVo", description = "通用职级标准版本历史响应结果")
public class HrGradeStandardVersionRespVo {

    @ApiModelProperty("标准ID")
    private Long id;

    @ApiModelProperty("版本号")
    private String versionCode;

    @ApiModelProperty("状态：0-草稿，1-已发布")
    private Integer status;

    @ApiModelProperty("状态名称")
    private String statusName;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间")
    private Date createTime;
}
