package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信ResignationHandoverCustomerRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverCustomerRespVo {
    @ApiModelProperty("交接方式：ERP_AND_WECOM双归属，WECOM_ONLY仅企微")
    private String handoverMode;

    @ApiModelProperty("有效关联的ERP客户")
    private java.util.List<ResignationManagedArchiveRespVo> matchedCustomers = new java.util.ArrayList<>();

    @ApiModelProperty("离职继承明细ID")
    private Long handoverDetailId;

    @ApiModelProperty("企微外部联系人ID")
    private Long externalCustomerId;

    @ApiModelProperty("企微external_userid")
    private String externalUserId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("CUSTOMER主关联ID")
    private Long customerRelationId;

    @ApiModelProperty("ERP客户档案ID")
    private Long archiveId;

    @ApiModelProperty("ERP客户联系人ID")
    private Long archiveContactId;

    @ApiModelProperty("接替企微员工ID")
    private Long takeoverInternalUserId;

    @ApiModelProperty("接替企微成员名称")
    private String takeoverUserName;

    @ApiModelProperty("接替ERP用户ID")
    private Long takeoverSysUserId;

    @ApiModelProperty("企微接替状态")
    private Integer transferStatus;

    @ApiModelProperty("ERP分管人处理状态")
    private Integer erpOwnerStatus;

    @ApiModelProperty("重试次数")
    private Integer retryCount;

    @ApiModelProperty("企微接替完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date transferTime;

    @ApiModelProperty("通用错误码")
    private String errorCode;

    @ApiModelProperty("通用错误说明")
    private String errorMessage;
}
