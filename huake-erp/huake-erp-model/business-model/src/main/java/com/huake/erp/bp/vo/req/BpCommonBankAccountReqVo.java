package com.huake.erp.bp.vo.req;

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
 * 付款申请单查询银行账户列表查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-19
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("付款申请单查询银行账户列表查询参数实体类")
public class BpCommonBankAccountReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 4543730610591332788L;

    @NotNull(message = "{NotNull.BpCommonBankAccountReqVo.sourceBillType}")
    @ApiModelProperty("原单类型")
    private Integer sourceBillType;

    @ApiModelProperty("原单关联业务伙伴id")
    private Long moduleId;

}
