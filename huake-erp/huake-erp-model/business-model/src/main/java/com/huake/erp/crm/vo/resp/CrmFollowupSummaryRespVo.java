package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户行待跟进原因摘要。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowupSummaryRespVo", description = "客户行待跟进原因摘要")
public class CrmFollowupSummaryRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前可见范围内去重后的原因类别数。
     */
    @ApiModelProperty("当前可见原因类别数")
    private Integer categoryCount = 0;

    /**
     * 仅存在一个原因类别时返回。
     */
    @ApiModelProperty("单一原因摘要")
    private CrmFollowupReasonSummaryRespVo singleReason;
}
