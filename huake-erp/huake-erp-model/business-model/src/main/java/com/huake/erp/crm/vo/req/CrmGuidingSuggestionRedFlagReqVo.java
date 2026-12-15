package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 指导建新增/修改
 *
 * @author heyangyang
 * @since 2023-11-29
 */
@Getter
@Setter
@ApiModel(value = "CrmGuidingSuggestionRedFlagReqVo")
public class CrmGuidingSuggestionRedFlagReqVo {

    @ApiModelProperty("指导建议id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CrmGuidingSuggestion.suggestionId}")
    private Long suggestionId;

    @ApiModelProperty("红旗标志")
    private Boolean redFlag;

}
