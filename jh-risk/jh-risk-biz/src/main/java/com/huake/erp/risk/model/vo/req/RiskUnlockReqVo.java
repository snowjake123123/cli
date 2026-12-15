package com.huake.erp.risk.model.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 风控-模块级临时解锁VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskUnlockReqVo", description = "风控-模块级临时解锁VO")
public class RiskUnlockReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7721394728104937575L;

    @ApiModelProperty("风控事件ID")
    @NotNull(message = "风控事件不能为空")
    private Long eventId;

    @ApiModelProperty("安全期时长 NONE-无 ONE_HOUR-1小时 FOUR_HOUR-4小时 TODAY-今日")
    @NotBlank(message = "安全期时长不能为空")
    private String unlockDuration;

    @ApiModelProperty("解锁原因，必填，最多 200 字")
    @NotBlank(message = "解锁原因不能为空")
    @Size(max = 200, message = "解锁原因最多 200 字")
    private String reason;

}
