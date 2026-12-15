package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 字段变更日志查询请求VO
 *
 * @author xiaokang
 * @since 2026-01-14
 */
@Data
@ApiModel(value = "FieldChangeLogQueryReqVo", description = "字段变更日志查询请求")
public class FieldChangeLogQueryReqVo {

    @ApiModelProperty(value = "业务对象名称", required = true, example = "InqSaleInquiry")
    @NotBlank(message = "业务对象名称不能为空")
    private String entityName;

    @ApiModelProperty(value = "业务主键ID", required = true, example = "1234567890")
    @NotNull(message = "业务主键ID不能为空")
    private Long entityId;

    @ApiModelProperty(value = "字段名（可选，查询特定字段的变更历史）", example = "customerName")
    private String fieldKey;

    @ApiModelProperty(value = "页码（可选，不传则返回全部）", example = "1")
    private Integer pageNum;

    @ApiModelProperty(value = "每页大小（可选，不传则返回全部）", example = "10")
    private Integer pageSize;
}
