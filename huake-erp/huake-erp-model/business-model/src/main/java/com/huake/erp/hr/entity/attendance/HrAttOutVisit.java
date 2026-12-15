package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 外出拜访明细。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_out_visit", excludeProperty = {"deleteFlag", "createBy", "updateBy", "updateTime"})
@ApiModel("外出拜访明细")
public class HrAttOutVisit extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("行号")
    private Integer rowNo;

    @ApiModelProperty("地点名称快照")
    private String placeName;

    @ApiModelProperty("详细地址快照")
    private String address;

    @ApiModelProperty("经度")
    private BigDecimal longitude;

    @ApiModelProperty("纬度")
    private BigDecimal latitude;

    @ApiModelProperty("拜访对象类型 58:客户档案 59:供货商 60:承运商 61:服务商 82:线索")
    private Integer objectType;

    @ApiModelProperty("拜访对象ID")
    private Long objectId;

    @ApiModelProperty("拜访对象名称快照")
    private String objectName;
}
