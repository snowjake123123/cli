package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 按客户编码执行待跟进操作的请求。
 *
 * @author 杨海生
 * @since 2026-10-30
 */
@Getter
@Setter
@ApiModel(value = "CrmFollowupRunReqVo", description = "指定客户待跟进操作请求")
public class CrmFollowupRunReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 执行待跟进操作的客户编码。
     */
    @NotBlank
    @ApiModelProperty(value = "客户编码", required = true, example = "CM-261029-000001")
    private String customerCode;

}
