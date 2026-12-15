package com.huake.erp.co.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 会议列表查询参数实体类
 *
 * @author jiangzc
 * @since 2025-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("会议取消相关参数传递")
public class CoConferenceCancelReqVo {
    @Serial
    private static final long serialVersionUID = -8382939849094549070L;

    @ApiModelProperty("0 我的会议， 1 团队会议")
    private Long id;

    @ApiModelProperty("目标状态")
    private Integer targetStatus;

    @ApiModelProperty("取消原因")
    private String cancelReason;

    @ApiModelProperty("是否发送给取消通知")
    private Boolean message;

}
