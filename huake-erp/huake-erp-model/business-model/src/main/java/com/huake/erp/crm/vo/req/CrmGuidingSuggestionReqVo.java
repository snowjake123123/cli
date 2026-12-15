package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.entity.CrmGuidingSuggestion;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 指导建新增/修改
 *
 * @author heyangyang
 * @since 2023-11-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmGuidingSuggestion对象", description = "客户指导建议表")
public class CrmGuidingSuggestionReqVo extends CrmGuidingSuggestion {

    @ApiModelProperty("当前客户ID")
    private Long currentCustomerId;

    /**
     * 指导建议分管人id列表
     */
    @ApiModelProperty(value = "指导建议分管人id列表")
    private List<Long> userIdList;

    /**
     * 指导建议分管人id列表
     */
    @ApiModelProperty(value = "创建人id列表")
    private List<Long> createByIdList;
    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

}
