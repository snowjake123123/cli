package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * UMail域名分页查询请求
 *
 * @author lwk
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailDomainPageReq", description = "UMail域名分页查询请求")
public class EdmUmailDomainPageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 1423707005232187803L;

    @ApiModelProperty("状态：1待验证 2验证通过 3验证失败")
    private Integer status;
}
