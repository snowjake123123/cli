package com.huake.erp.fms.workbench.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 退税工作台最近操作记录响应（当月按操作时间倒序，R-27/D-28）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "OperationLogRespVo", description = "退税工作台最近操作记录响应")
public class OperationLogRespVo {

    @ApiModelProperty("操作记录主表 ID")
    private Long id;

    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operationTime;

    @ApiModelProperty("操作人姓名")
    private String operationByName;

    @ApiModelProperty("操作类型：1-15 固定枚举（TaxRefundOperationTypeEnum）")
    private Integer operationType;

    @ApiModelProperty("操作类型名称")
    private String operationTypeName;

    @ApiModelProperty("操作说明快照，如「导入报关单 3 单」")
    private String operationDesc;

    @ApiModelProperty("操作数量（单数/份数口径）")
    private Integer operationCount;
}
