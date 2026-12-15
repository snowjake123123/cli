package com.huake.erp.pm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 生产领料单分页查询条件
 *
 * @author heyangyang
 * @since 2025-07-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmProductionRequisitionMaterialReqVo", description = "生产领料单分页查询条件")
public class PmProductionRequisitionMaterialReqVo extends PageVO implements Serializable {

    @ApiModelProperty("生产领料单id")
    private Long requisitionId;

}
