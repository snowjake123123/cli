package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件归并DTO
 *
 * @author 杨海生
 * @since 2026-03-05
 */
@Data
@ApiModel(value = "MailMergerDto", description = "邮件归并DTO")
public class MailMergerDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "邮箱归并id")
    private Long mailMergerId;

    @ApiModelProperty(value = "邮件id")
    private Long mailId;

    @ApiModelProperty(value = "源单类型(BizSourceBillTypeEnum)58:客户档案 59:供货商 60:承运商 61:往来单位")
    private Integer sourceBillType;

    @ApiModelProperty(value = "档案名称")
    private String sourceBillName;

    @ApiModelProperty(value = "源单id")
    private Long sourceBillId;

    @ApiModelProperty(value = "创建者")
    private Long createBy;

    @ApiModelProperty(value = "创建者名称")
    private String createByName;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
