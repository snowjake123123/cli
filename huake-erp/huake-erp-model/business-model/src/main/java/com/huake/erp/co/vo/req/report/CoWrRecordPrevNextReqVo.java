package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-报告上一条/下一条查询参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordPrevNextReqVo", description = "工作报告中心-报告上一条/下一条查询参数")
public class CoWrRecordPrevNextReqVo implements Serializable {

    @ApiModelProperty("报告ID")
    private Long recordId;

    @ApiModelProperty("方向 PREV上一条 NEXT下一条")
    private String direction;

    @ApiModelProperty("列表筛选条件JSON（与列表查询参数一致，用于保持翻页范围与列表一致）")
    private String queryJson;
}
