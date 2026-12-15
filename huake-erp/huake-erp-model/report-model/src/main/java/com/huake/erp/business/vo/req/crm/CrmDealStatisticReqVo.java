package com.huake.erp.business.vo.req.crm;

import com.huake.erp.business.vo.req.user.UserPermissionReportVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 成交客户分析表请求参数
 *
 * @author heyangyang
 * @since 2025-05-15
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmDealStatisticReqVo", description = "成交客户分析表请求参数")
public class CrmDealStatisticReqVo extends UserPermissionReportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2188880610282660659L;

    /**
     * 是否查询公海客户
     */
    @ApiModelProperty(value = "用户id集合", hidden = true)
    private Boolean openPool = true;

}
