package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 考勤组地点引用请求（二选一：placeId 复用组织级已有地点，或 placeId 为空携带新增地点信息）。
 *
 * <p>组内直接新增地址时 placeId 为空，携带 placeName/address/longitude/latitude，
 * 保存时先建 hr_att_place 再建立本组引用；有效范围仅作用于本组引用。</p>
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组地点引用请求")
public class HrAttGroupPlaceReqVo {

    @ApiModelProperty("地点ID（复用已有地点时必填；组内直接新增时为空）")
    private Long placeId;

    @Size(min = 1, max = 30, message = "{Size.HrAttGroupPlaceReqVo.placeName}")
    @ApiModelProperty("考勤地点名称（组内直接新增时必填，1~30字）")
    private String placeName;

    @ApiModelProperty("考勤详细地址（组内直接新增时必填）")
    private String address;

    @ApiModelProperty("经度（组内直接新增时必填）")
    private BigDecimal longitude;

    @ApiModelProperty("纬度（组内直接新增时必填）")
    private BigDecimal latitude;

    @ApiModelProperty("有效范围（米），默认300；仅作用于本组引用")
    private Integer validRangeMeter;
}