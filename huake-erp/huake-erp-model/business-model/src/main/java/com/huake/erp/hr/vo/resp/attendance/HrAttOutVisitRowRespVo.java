package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * APP 签到页外出申请拜访行（对象选择器第一优先级展示，不含经纬度）。
 *
 * @author lwk
 * @since 2026-09-28
 */
@Getter
@Setter
@ApiModel("APP签到页外出申请拜访行")
public class HrAttOutVisitRowRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用于拜访行展示和标识；签到提交不回传此值，由后端按申请与对象自动匹配。
     */
    @ApiModelProperty("拜访行ID，仅用于展示标识；提交签到无需回传")
    private Long outTravelRowId;

    @ApiModelProperty("行号")
    private Integer rowNo;

    @ApiModelProperty("地点名称")
    private String placeName;

    @ApiModelProperty("详细地址")
    private String address;

    @ApiModelProperty("拜访对象类型：58客户档案 59供货商 60承运商 61服务商 82线索")
    private Integer objectType;

    @ApiModelProperty("拜访对象类型名称")
    private String objectTypeName;

    @ApiModelProperty("拜访对象ID")
    private Long objectId;

    @ApiModelProperty("拜访对象名称快照")
    private String objectName;
}
