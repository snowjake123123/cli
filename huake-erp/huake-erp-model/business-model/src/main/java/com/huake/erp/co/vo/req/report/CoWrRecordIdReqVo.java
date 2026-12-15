package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 工作报告中心-报告ID参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordIdReqVo", description = "工作报告中心-报告ID参数")
public class CoWrRecordIdReqVo implements Serializable {

    @ApiModelProperty("报告ID")
    private Long recordId;

    @ApiModelProperty("报告ID集合")
    private List<Long> recordIds;
}
