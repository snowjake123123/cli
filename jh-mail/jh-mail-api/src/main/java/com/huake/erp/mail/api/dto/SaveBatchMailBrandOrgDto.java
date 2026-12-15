package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Collection;

/**
 * 批量保存邮箱品牌请求参数
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "SaveBatchMailBrandOrgDto", description = "批量保存邮箱品牌请求参数")
public class SaveBatchMailBrandOrgDto implements Serializable {
    
    @ApiModelProperty(value = "邮箱品牌列表", required = true)
    private Collection<MailBrandDto> mailBrands;
}