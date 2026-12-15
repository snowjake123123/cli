package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 销售询价单详情响应实体类
 *
 * @author jiangzc
 * @since 2024-08-06
 */
@Getter
@Setter
@ToString
@ApiModel("销售询价单权限")
public class BizSaleInquirySheetAuthorityRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6264753932271174145L;

    @ApiModelProperty("是否有询价人相关权限")
    private Boolean inquiryAuthority = false;

    @ApiModelProperty("是否有接收人相关权限")
    private Boolean receivedAuthority = false;

}
