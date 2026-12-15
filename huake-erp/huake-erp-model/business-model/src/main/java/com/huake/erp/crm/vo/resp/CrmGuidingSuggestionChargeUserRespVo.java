package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmGuidingSuggestionChargeUser;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * 指导建议接收人信息
 *
 * @author heyangyang
 * @since 2023-11-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmGuidingSuggestionChargeUserRespVo", description = "CrmGuidingSuggestionChargeUserRespVo")
public class CrmGuidingSuggestionChargeUserRespVo extends CrmGuidingSuggestionChargeUser {

    /**
     * 分管人信息
     */
    @ApiModelProperty(value = "分管人信息")
    private String userName;

}
