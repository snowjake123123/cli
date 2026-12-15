package com.huake.erp.business.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-11-27
 */

@Getter
@Setter
@ApiModel("档案关联状态信息")
public class ArchiveRelationStatusDto implements Serializable {

    @ApiModelProperty("沟通联系人id")
    private Long whatsAppContactId;

    @ApiModelProperty("客户档案关联状态")
    private Boolean hasCustomerRelation;

    @ApiModelProperty("供货商档案关联状态")
    private Boolean hasSupplierRelation;

    @ApiModelProperty("承运商档案关联状态")
    private Boolean hasCarrierRelation;

    @ApiModelProperty("服务商档案关联状态")
    private Boolean hasProviderRelation;
}
