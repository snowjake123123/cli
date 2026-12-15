package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 拜访记录详情入参。
 *
 * @author sunxk
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("拜访记录详情入参")
public class MarketingExhibitionVisitDetailReqVo extends PermissionParamVo {

    @ApiModelProperty(value = "当前租户ID", hidden = true)
    private Long tenantId;

    @ApiModelProperty(value = "当前组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty("拜访记录ID")
    private Long id;
}
