package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 付款申请单源单对象 VO
 *
 * @author xiaokang
 * @since 2026-02-10
 */
@Data
@ApiModel("付款申请单源单对象")
public class FmsExpenseApplySourceRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4156171929895815968L;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("源制单人id")
    private Long sourcePreparedBy;

    @ApiModelProperty("源制单人名称")
    private String sourcePreparedName;

}
