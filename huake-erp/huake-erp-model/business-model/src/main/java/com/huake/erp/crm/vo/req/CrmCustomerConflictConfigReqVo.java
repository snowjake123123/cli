package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 客户冲突配置请求VO
 *
 * @author lwk
 * @since 2026-02-25
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerConflictConfigReqVo", description = "客户冲突配置请求VO")
public class CrmCustomerConflictConfigReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("冲突字段列表")
    private List<String> conflictFields;
}