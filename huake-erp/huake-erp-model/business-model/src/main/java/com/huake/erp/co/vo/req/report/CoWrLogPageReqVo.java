package com.huake.erp.co.vo.req.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 工作报告中心-操作日志分页查询参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoWrLogPageReqVo", description = "工作报告中心-操作日志分页查询参数")
public class CoWrLogPageReqVo extends PageVO implements Serializable {

    @ApiModelProperty("对象类型 1规则 2模板 3报告")
    private Integer objectType;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("操作人ID集合")
    private List<Long> operatorIds;

    @ApiModelProperty("排序字段 createTime")
    private String sortBy;

    @ApiModelProperty("排序方式 asc/desc")
    private String sortType;

    @ApiModelProperty("漏斗字段类型 operator操作人")
    private String funnelFieldType;

    @ApiModelProperty("开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;
}
