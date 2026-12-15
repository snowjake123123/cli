package com.huake.erp.business.vo.req.crm;

import com.huake.erp.business.vo.req.user.UserPermissionReportVo;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 客户跟进方式分析报表请求参数
 *
 * @author heyangyang
 * @since 2025-04-23
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmFollowUpMethodStatisticReqVo", description = "客户跟进方式分析报表请求参数")
public class CrmFollowUpMethodStatisticReqVo extends UserPermissionReportVo {


    @Serial
    private static final long serialVersionUID = 7024040775856728567L;
}
