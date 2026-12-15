package com.huake.erp.hr.vo.resp.scheme;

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
 * 绩效方案列表分页数据实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString
@ApiModel("绩效方案列表分页数据实体类")
public class PerfSchemePageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7784951996442957592L;

    @ApiModelProperty("方案id")
    private Long id;

    @ApiModelProperty("方案编号")
    private String code;

    @ApiModelProperty("方案状态")
    private Integer status;

    @ApiModelProperty("考核类型")
    private Integer type;

    @ApiModelProperty("方案名称")
    private String name;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @ApiModelProperty("考核周期")
    private Integer cycleType;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("考核对象")
    private String assessmentObject;

    @ApiModelProperty("评估时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date evaluateTime;

    @ApiModelProperty("格式化后的考核周期")
    private String cycleTimeStr;

}
