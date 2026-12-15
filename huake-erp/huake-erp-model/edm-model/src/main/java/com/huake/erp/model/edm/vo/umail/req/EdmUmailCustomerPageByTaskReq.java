package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 根据异步任务分页读取邮件客户请求
 *
 * @author lwk
 * @since 2026-03-26
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailCustomerPageByTaskReq", description = "根据异步任务分页读取邮件客户请求")
public class EdmUmailCustomerPageByTaskReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "异步任务ID")
    private Long taskId;
}
