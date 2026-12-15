package com.huake.erp.model.edm.vo.resp;

import com.huake.erp.model.edm.vo.BomEnquiryCheckVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2024-09-26
 */
@Getter
@Setter
public class BomEnquiryCheckRespVo extends BomEnquiryCheckVo {

    @ApiModelProperty(value = "客户是否存在")
    private Boolean customerNeedReplace = Boolean.FALSE;

    @ApiModelProperty(value = "联系人是否存在")
    private Boolean contactNeedReplace = Boolean.FALSE;
}
