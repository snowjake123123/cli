package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmProductionRequisitionMaterial;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 生产领料单物料信息
 *
 * @author heyangyang
 * @since 2025-07-22
 */

@Getter
@Setter
@ApiModel(value = "生产领料单物料信息", description = "生产领料单物料信息")
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class PmProductionRequisitionMaterialUpsertReqVo extends PmProductionRequisitionMaterial implements Serializable {
}
