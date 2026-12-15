package com.huake.erp.wecom.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * 分页查询企微外部联系人请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ExternalCustomerPageReqVo extends PageVO {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerPageReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "是否允许查看未关联客户", hidden = true)
    private transient Boolean includeUnmatched = false;
}
