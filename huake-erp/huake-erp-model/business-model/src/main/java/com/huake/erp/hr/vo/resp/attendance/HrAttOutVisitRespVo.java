package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 外出拜访行响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("外出拜访行响应")
public class HrAttOutVisitRespVo {

    @ApiModelProperty("行号")
    private Integer rowNo;

    @ApiModelProperty("地点名称")
    private String placeName;

    @ApiModelProperty("详细地址")
    private String address;

    @ApiModelProperty("经度")
    private BigDecimal longitude;

    @ApiModelProperty("纬度")
    private BigDecimal latitude;

    @ApiModelProperty("拜访对象类型")
    private Integer objectType;

    @ApiModelProperty("拜访对象ID")
    private Long objectId;

    @ApiModelProperty("拜访对象名称快照")
    private String objectName;
}
