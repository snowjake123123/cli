package com.huake.erp.risk.model.vo.resp;

import com.huake.erp.risk.model.entity.RiskUnlockLog;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 风控-解锁记录响应VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskUnlockLogRespVo", description = "风控-解锁记录响应VO")
public class RiskUnlockLogRespVo extends RiskUnlockLog {

    @Serial
    private static final long serialVersionUID = 1179394728104937505L;

    @ApiModelProperty("被解锁用户姓名")
    private String userName;

    @ApiModelProperty("模块名称")
    private String moduleName;

}
