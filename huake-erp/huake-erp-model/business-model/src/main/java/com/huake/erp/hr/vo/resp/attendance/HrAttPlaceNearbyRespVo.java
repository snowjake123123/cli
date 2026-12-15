package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 附近地点响应（20米复用提示）：包含地点信息与直线距离（米）。
 *
 * @author lwk
 * @since 2026-09-16
 */
@Getter
@Setter
@ApiModel("附近地点响应（20米复用提示）")
public class HrAttPlaceNearbyRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("考勤地点名称")
    private String groupName;

    @ApiModelProperty("考勤地点名称")
    private String placeName;

    @ApiModelProperty("考勤详细地址")
    private String address;

    @ApiModelProperty("有效范围（米）")
    private Integer validRangeMeter;

    @ApiModelProperty("经度")
    private BigDecimal longitude;

    @ApiModelProperty("纬度")
    private BigDecimal latitude;

    @ApiModelProperty("与传入坐标的直线距离（米）")
    private Double distance;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
