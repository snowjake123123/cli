package com.huake.erp.crm.vo.req.app;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 公海公用搜索条件
 *
 * @author heyangyang
 * @since 2024-01-31
 */

@Getter
@Setter
@ApiModel(value = "CrmOpenPoolBaseConditionAppReqVo", description = "CrmOpenPoolBaseConditionAppReqVo对象")
public class CrmOpenPoolBaseConditionAppReqVo implements Serializable {

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 分管人id集合
     */
    @ApiModelProperty(value = "分管人id集合")
    private List<Long> chargeUserIdList;

}
