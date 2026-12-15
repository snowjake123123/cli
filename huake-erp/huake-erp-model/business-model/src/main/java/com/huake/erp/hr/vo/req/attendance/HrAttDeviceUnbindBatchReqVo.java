package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 设备批量解绑请求。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("设备批量解绑请求")
public class HrAttDeviceUnbindBatchReqVo {

    @NotEmpty(message = "{NotEmpty.HrAttDeviceUnbindBatchReqVo.ids}")
    @ApiModelProperty("绑定记录ID列表")
    private List<Long> ids;

    @Size(max = 500, message = "{Size.HrAttDeviceUnbindBatchReqVo.reason}")
    @ApiModelProperty("解绑原因，0~500字")
    private String reason;
}
