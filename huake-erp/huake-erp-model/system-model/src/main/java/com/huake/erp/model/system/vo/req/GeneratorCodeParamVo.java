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
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 编码生成入参
 *
 * @author xiaokang
 * @since 2025-06-10
 */
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "GeneratorCodeParamVo", description = "编码生成入参")
public class GeneratorCodeParamVo {

    @ApiModelProperty("业务单据枚举")
    private SysRuleBillCodeEnum ruleBillCodeEnum;

    @NotNull(message = "{NotNull.GeneratorCodeParamVo.billTypeEnum}")
    @ApiModelProperty("单据类型")
    private BizSourceBillTypeEnum billTypeEnum;

    @NotNull(message = "{NotNull.GeneratorCodeParamVo.billId}")
    @ApiModelProperty("业务单据id")
    private Long billId;

    @ApiModelProperty("业务编码")
    private String billCode;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("重试次数")
    private AtomicInteger retryCount = new AtomicInteger(0);

    public GeneratorCodeParamVo(SysRuleBillCodeEnum ruleBillCodeEnum, BizSourceBillTypeEnum billTypeEnum, Long billId, String billCode, Long orgId, Long tenantId) {
        this.ruleBillCodeEnum = ruleBillCodeEnum;
        this.billTypeEnum = billTypeEnum;
        this.billId = billId;
        this.billCode = billCode;
        this.orgId = orgId;
        this.tenantId = tenantId;
    }

}
