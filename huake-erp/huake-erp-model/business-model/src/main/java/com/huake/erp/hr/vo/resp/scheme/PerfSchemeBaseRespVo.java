package com.huake.erp.hr.vo.resp.scheme;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 绩效方案基本信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-08
 */
@Getter
@Setter
@ToString
@ApiModel("绩效方案基本信息响应实体类")
public class PerfSchemeBaseRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2084798272617217897L;

    @ApiModelProperty("方案id")
    private Long id;

    @ApiModelProperty("方案编号")
    private String code;

    @ApiModelProperty("方案状态")
    private Integer status;

    @ApiModelProperty("方案名称")
    private String name;

    @ApiModelProperty("考核类型")
    private Integer type;

    @ApiModelProperty("流程id")
    private Long instanceId;

    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @ApiModelProperty("考核周期类型 0 月度 1 第一季度 2 第二季度 3 第三季度 4 第四季度 5 年度")
    private Integer cycleType;

    @ApiModelProperty("考核周期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date cycleTime;

    @ApiModelProperty("评估时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date evaluateTime;

    @ApiModelProperty("评估期限（新增时保存设置中信息）")
    private Integer evaluationPeriod;

    @ApiModelProperty("总权重/分值类型")
    private Integer ruleValueType;

    @ApiModelProperty("总权重/分值")
    private BigDecimal ruleValue;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("创建人Id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
