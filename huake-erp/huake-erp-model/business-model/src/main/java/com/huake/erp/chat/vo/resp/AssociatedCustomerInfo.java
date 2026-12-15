package com.huake.erp.chat.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2025-11-25
 */
@Getter
@Setter
public class AssociatedCustomerInfo extends PrimaryAssociatedCustomerInfo {

    @ApiModelProperty
    private Boolean isPrimaryWhatsApp;

    @ApiModelProperty("客户关联联系人id")
    private Long archiveContactId;
}
