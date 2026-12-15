package com.huake.erp.pm.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.pm.entity.PmProductionRequisitionMaterial;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 领料单物料信息
 *
 * @author heyangyang
 * @since 2025-07-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class PmProductionRequisitionMaterialRespVo extends PmProductionRequisitionMaterial implements Serializable {

    @ApiModelProperty(value = "BOM编码")
    @TableField("bom_code")
    private String bomCode;

    @ApiModelProperty(value = "BOM版本号")
    @TableField("bom_version")
    private String bomVersion;

    @ApiModelProperty(value = "建议材料数量")
    @TableField("suggested_material_quantity")
    private BigDecimal suggestedMaterialQuantity;

    @ApiModelProperty(value = "生产任务单退料数量")
    private BigDecimal productionRefundMaterialQuantity;

    /**
     * 生产任务单领料需求量（biz_production_material.material_quantity），
     * 供仓库仓位弹窗展示"订单数量"
     */
    @ApiModelProperty(value = "生产任务单领料需求量")
    private BigDecimal orderNum;

}
