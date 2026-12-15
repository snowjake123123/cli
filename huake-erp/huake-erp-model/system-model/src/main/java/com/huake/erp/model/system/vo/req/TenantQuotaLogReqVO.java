package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-06-30
 */

@Getter
@Setter
@ToString
@ApiModel(value = "TenantQuotaLogReqVO", description = "TenantQuotaLogReqVO")
public class TenantQuotaLogReqVO extends PageVO {

    @ApiModelProperty
    private Long tenantId;

    @ApiModelProperty("明细类型")
    private List<Long> logType;

    private String sortField;

    private String sortMark;
}
