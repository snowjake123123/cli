package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmProductionRequisition;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 生产领料单基础信息
 *
 * @author heyangyang
 * @since 2025-07-21
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class PMProductionRequisitionRespVo extends PmProductionRequisition implements Serializable {

    @ApiModelProperty(value = "领料人名称")
    private String pickerName;

    @ApiModelProperty(value = "协作人名称")
    private String cooperationName;

    @ApiModelProperty(value = "生产任务单编号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "生产部门id")
    private Long productionDeptId;

    @ApiModelProperty(value = "生产部门")
    private String productionDeptName;

    @ApiModelProperty(value = "源制单人id")
    private Long sourceBillPreparedId;

    @ApiModelProperty(value = "源制单人名称")
    private String sourceBillPreparedName;

    @ApiModelProperty(value = "销售订单id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单制单人id")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售源制单人名称")
    private String saleCreateName;

}
