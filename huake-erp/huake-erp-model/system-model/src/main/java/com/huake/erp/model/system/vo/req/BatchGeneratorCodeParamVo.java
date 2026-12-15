package com.huake.erp.model.system.vo.req;


import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.Set;

/**
 * 编码批量生成入参
 *
 * @author xiaokang
 * @since 2025-06-10
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BatchGeneratorCodeParamVo", description = "编码生成入参")
public class BatchGeneratorCodeParamVo {

    @ApiModelProperty("业务单据枚举")
    private SysRuleBillCodeEnum ruleBillCodeEnum;

    @NotNull(message = "{NotNull.BatchGeneratorCodeParamVo.billTypeEnum}")
    @ApiModelProperty("单据类型")
    private BizSourceBillTypeEnum billTypeEnum;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("业务id和业务编码集合")
    private Set<BizBillIdAndBillCode> billIdAndBillCodes;

}
