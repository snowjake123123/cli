package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 考勤组地点引用响应（含组织级地点详情，供详情/维护页地图展示）。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组地点引用响应")
public class HrAttGroupPlaceRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("地点ID（hr_att_place.id）")
    private Long placeId;

    @FieldName("地点名称")
    @ApiModelProperty("地点名称")
    private String placeName;

    @FieldName("考勤详细地址")
    @ApiModelProperty("考勤详细地址")
    private String address;

    @FieldName("经度（脱敏）")
    @HrAttLogValue(masked = true)
    @ApiModelProperty("经度")
    private BigDecimal longitude;

    @FieldName("纬度（脱敏）")
    @HrAttLogValue(masked = true)
    @ApiModelProperty("纬度")
    private BigDecimal latitude;

    @FieldName("有效范围（米）")
    @ApiModelProperty("有效范围（米），仅作用于本组引用")
    @HrAttLogValue(unit = "米")
    private Integer validRangeMeter;
}
