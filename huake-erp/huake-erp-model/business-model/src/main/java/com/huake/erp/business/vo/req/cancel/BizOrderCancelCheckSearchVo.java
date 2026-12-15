package com.huake.erp.business.vo.req.cancel;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * 订单发起作废入参VO
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizOrderCancelCheckSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 6368263909711974390L;

    @ApiModelProperty("源订单ID")
    @NotNull(message = "{NotNull.BizOrderCancelCheckSearchVo.sourceOrderId}")
    private Long sourceOrderId;

    @ApiModelProperty("源订单类型")
    @NotNull(message = "{NotNull.BizOrderCancelCheckSearchVo.sourceOrderType}")
    private Integer sourceOrderType;

    @ApiModelProperty("处理结果 0-未处理 1-同意 2-拒绝")
    private List<Integer> approvalResultList;

    @ApiModelProperty("类型 0-作废 1-关闭")
    private List<Integer> flowTypeList;
}
