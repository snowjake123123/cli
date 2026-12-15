package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-23
 */
@Getter
@Setter
@ToString
@ApiModel(description = "指标信息管理", value = "PerfIndicatorInfoRespVo")
public class PerfIndicatorInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8806298804744561093L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("标签颜色")
    private String colour;

    @ApiModelProperty("信息值")
    private String description;

    @ApiModelProperty("信息状态")
    private Boolean status;

    /** PerfIndicatorInfoTypeEnum */
    @ApiModelProperty("信息类型，0:权重，1:来源，2:标签")
    private Integer type;

    @ApiModelProperty("创建人姓名")
    private String createName;
    private Long createBy;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
