package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 跨组20米复用提示请求。
 *
 * @author lwk
 * @since 2026-09-16
 */
@Getter
@Setter
@ApiModel("跨组20米复用提示请求")
public class HrAttGroupNearbyReqVo {

    @ApiModelProperty("考勤组ID（修改时必填，新增时空，为空时不排除本组已引用地点）")
    private Long groupId;

    @NotNull(message = "{NotNull.HrAttGroupNearbyReqVo.longitude}")
    @ApiModelProperty("经度")
    private BigDecimal longitude;

    @NotNull(message = "{NotNull.HrAttGroupNearbyReqVo.latitude}")
    @ApiModelProperty("纬度")
    private BigDecimal latitude;
}
