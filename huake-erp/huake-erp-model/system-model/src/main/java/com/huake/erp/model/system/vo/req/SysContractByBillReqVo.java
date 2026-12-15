package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 根据单据ID查询已绑定的合同
 *
 * @author xiaokang
 * @since 2026-05-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("根据单据ID查询已绑定的合同请求封装")
public class SysContractByBillReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "单据ID", required = true)
    @NotNull(message = "{NotNull.SysContractByBillReqVo.billId}")
    private Long billId;


    @ApiModelProperty("来源类型：3采购、12内销、13出口、112委外")
    private Integer billType;

}
