package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 企微客户关联ERP客户档案的分管人信息。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微客户关联ERP客户档案分管人")
public class WecomArchiveOwnerRespVo extends BaseModel {

    private Long id;
    private Long customerId;
    private Long userId;
    private String userName;
    private String freeReason;
    private I18nParam freeReasonI18n;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date contactTime;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date calculatedContactTime;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date dealTime;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date calculatedDealTime;
    private Boolean followedUp;
    private Boolean lastPersonCharge;
    private Integer followedUpType;
    private String followedUpReason;
    private I18nParam followedUpReasonI18n;
    private Date releaseDate;
    private Long orgId;

    @ApiModelProperty("用户真实姓名")
    private String realName;

    @ApiModelProperty("工号")
    private String userNo;
}
