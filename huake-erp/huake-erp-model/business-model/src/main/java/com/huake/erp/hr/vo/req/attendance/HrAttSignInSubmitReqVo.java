package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * APP 工作签到提交参数。
 *
 * @author lwk
 * @since 2026-09-24
 */
@Getter
@Setter
@ApiModel("APP工作签到提交参数")
public class HrAttSignInSubmitReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("关联外出申请ID，可为空")
    private Long outApplyId;

    /**
     * 签到对象类型，后端与关联外出申请中的对象ID共同匹配拜访行。
     */
    @ApiModelProperty("拜访对象类型：58客户档案 59供货商 60承运商 61服务商 82线索；关联外出时由后端按类型和ID自动匹配拜访行")
    private Integer objectType;

    /**
     * 拜访对象档案主键，选择对象时与类型和名称一起提交。
     */
    @ApiModelProperty("拜访对象ID（档案主键），objectType 非空时必填；无需传拜访行ID")
    private Long objectId;

    /**
     * 未匹配申请拜访行时固化的对象名称，匹配成功则使用拜访行内的名称快照。
     */
    @ApiModelProperty("拜访对象名称快照；匹配外出拜访行后取行内快照，否则使用本字段")
    private String objectName;

    @ApiModelProperty("签到地址名称")
    @Size(max = 512)
    private String signInAddress;

    @ApiModelProperty("签到经度")
    private BigDecimal signInLongitude;

    @ApiModelProperty("签到纬度")
    private BigDecimal signInLatitude;

    @ApiModelProperty("签到定位精度，单位米")
    private BigDecimal signInAccuracy;

    @ApiModelProperty("签到照片")
    private BizFileReq fileReq;
}
