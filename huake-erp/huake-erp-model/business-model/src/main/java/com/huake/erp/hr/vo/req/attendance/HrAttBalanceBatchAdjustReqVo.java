package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 修改批次余额请求（发放记录行入口，PRD 3.4.13.3）。
 *
 * <p>仅手动发放且未使用、未冻结的批次可修改；员工与假期类型取自批次自身，不由客户端传入。
 * 数量按该批次的假期时长单位表达：天制／半天制为天，小时制为小时，均必须为 0.5 的正整数倍。</p>
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@Setter
@ApiModel("修改批次余额请求")
public class HrAttBalanceBatchAdjustReqVo {

    /**
     * 余额批次ID（发放记录行）
     */
    @NotNull(message = "{NotNull.HrAttBalanceBatchAdjustReqVo.balanceId}")
    @ApiModelProperty("余额批次ID")
    private Long balanceId;

    /**
     * 修改方向：1增加余额 2减少余额
     */
    @NotNull(message = "{NotNull.HrAttBalanceBatchAdjustReqVo.adjustDirection}")
    @ApiModelProperty("修改方向：1增加余额 2减少余额")
    private Integer adjustDirection;

    /**
     * 修改数量（按假期时长单位：天制/半天制为天，小时制为小时），必须为0.5的正整数倍且大于0
     */
    @NotNull(message = "{NotNull.HrAttBalanceBatchAdjustReqVo.adjustQty}")
    @ApiModelProperty("修改数量（按假期时长单位：天制/半天制为天，小时制为小时），0.5的正整数倍且大于0")
    private BigDecimal adjustQty;

    /**
     * 说明
     */
    @NotBlank(message = "{NotBlank.HrAttBalanceBatchAdjustReqVo.remark}")
    @Size(min = 1, max = 500, message = "{Size.HrAttBalanceBatchAdjustReqVo.remark}")
    @ApiModelProperty("说明")
    private String remark;
}
