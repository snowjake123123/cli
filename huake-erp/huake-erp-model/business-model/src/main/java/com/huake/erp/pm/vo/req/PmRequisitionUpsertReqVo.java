package com.huake.erp.pm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 生产领料单新增/修改
 *
 * @author heyangyang
 * @since 2025-07-22
 */

@Getter
@Setter
@ApiModel(value = "生产领料单信息", description = "生产领料单新增/修改")
public class PmRequisitionUpsertReqVo implements Serializable {

    @ApiModelProperty("生产领料单信息")
    @NotNull(message = "{NotNull.PmRequisitionUpsertReqVo.requisition}")
    @Valid
    private PmProductionRequisitionUpsertReqVo requisition;

    @ApiModelProperty("生产领料单物料信息")
    @NotNull(message = "{NotNull.PmRequisitionUpsertReqVo.materialList}")
    @Size(min = 1, message = "{Size.PmRequisitionUpsertReqVo.materialList}")
    @Valid
    private List<PmProductionRequisitionMaterialUpsertReqVo> materialList;

}
