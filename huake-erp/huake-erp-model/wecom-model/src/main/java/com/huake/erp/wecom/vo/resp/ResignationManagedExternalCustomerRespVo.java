package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * ERP客户主关联的企微外部联系人。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@ApiModel("ERP客户主关联的企微外部联系人")
public class ResignationManagedExternalCustomerRespVo {

    @ApiModelProperty("企微客户档案关系ID")
    private Long relationId;

    @ApiModelProperty("企微外部联系人镜像ID")
    private Long externalCustomerId;

    @ApiModelProperty("企微external_userid")
    private String externalUserId;

    @ApiModelProperty("企微外部联系人名称")
    private String externalCustomerName;

    @ApiModelProperty("ERP客户联系人ID")
    private Long archiveContactId;
}
