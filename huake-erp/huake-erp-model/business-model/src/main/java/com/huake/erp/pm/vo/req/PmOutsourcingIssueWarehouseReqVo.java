package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 委外发料单仓库仓位查询入参。
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Getter
@Setter
@ApiModel(value = "PmOutsourcingIssueWarehouseReqVo", description = "委外发料单仓库仓位查询入参")
public class PmOutsourcingIssueWarehouseReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 委外发料单 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingIssueWarehouseReqVo.issueId}")
    @ApiModelProperty(value = "委外发料单ID", required = true)
    private Long issueId;

    /**
     * 委外发料物料行 ID。
     */
    @NotNull(message = "{NotNull.PmOutsourcingIssueWarehouseReqVo.materialId}")
    @ApiModelProperty(value = "委外发料物料行ID", required = true)
    private Long materialId;
}
