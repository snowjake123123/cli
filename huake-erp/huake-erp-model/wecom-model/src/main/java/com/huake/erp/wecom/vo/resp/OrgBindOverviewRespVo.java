package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * ERP组织与企微组织绑定概览响应。
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgBindOverviewRespVo extends OrgBindRespVo {

    /**
     * 当前在职企微内部员工总数。
     */
    @ApiModelProperty("当前在职企微内部员工总数")
    private Long internalUserTotal;

    /**
     * 已建立有效ERP用户匹配关系的内部员工数量。
     */
    @ApiModelProperty("已匹配内部员工数量")
    private Long internalUserMatched;

    /**
     * 未匹配匹配内部员工数量。
     */
    @ApiModelProperty("未匹配匹配内部员工数量")
    private Long unInternalUserMatched;

    /**
     * 当前有效企微外部联系人总数。
     */
    @ApiModelProperty("当前有效企微外部联系人总数")
    private Long externalCustomerTotal;

    /**
     * 已建立至少一条有效ERP档案关系的外部联系人数量。
     */
    @ApiModelProperty("已匹配外部联系人数量")
    private Long externalCustomerMatched;

    /**
     * 未匹配外部联系人数量。
     */
    @ApiModelProperty("未匹配外部联系人数量")
    private Long unExternalCustomerMatched;
}
