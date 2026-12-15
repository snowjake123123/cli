package com.huake.erp.risk.model.vo.req;

import com.huake.erp.risk.model.entity.RiskGlobalTierItem;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 风控-全局梯次保存VO（头 + 明细整体覆盖保存）
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskGlobalTierSaveVo", description = "风控-全局梯次保存VO")
public class RiskGlobalTierSaveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3321394728104937571L;

    @ApiModelProperty("全局梯次基线ID，新增可为空")
    private Long tierId;

    @ApiModelProperty("通知方式 STATION-站内信 EMAIL-邮件")
    @NotEmpty(message = "通知方式至少选择一项")
    private List<String> notifyChannels;

    @ApiModelProperty("自动解锁策略 DAWN-凌晨自动解锁 FORCE-强制N小时")
    @NotNull(message = "自动解锁策略不能为空")
    private String unlockPolicy;

    @ApiModelProperty("强制解锁时长(小时)，unlockPolicy=FORCE 时必填")
    private Integer forceUnlockHours;

    @ApiModelProperty("启用状态 0-停用 1-启用")
    private Integer enabled;

    @ApiModelProperty("梯次明细行，至少 1 行")
    @NotEmpty(message = "梯次明细至少配置一行")
    @Valid
    private List<RiskGlobalTierItem> items;

}
