package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 企业微信ResignationHandoverPrecheckRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverPrecheckRespVo {
    @ApiModelProperty("离职员工")
    private ResignationHandoverUserRespVo handoverUser;

    @ApiModelProperty("可用接替人")
    private List<ResignationHandoverUserRespVo> takeoverUsers = new ArrayList<>();

    @ApiModelProperty("企微待分配客户")
    private List<ResignationHandoverCustomerRespVo> customers = new ArrayList<>();

    @ApiModelProperty("待分配客户总数")
    private Integer totalCount;

    @ApiModelProperty("存在CUSTOMER主关联的客户数")
    private Integer matchedCustomerCount;

    @ApiModelProperty("仅转移企微归属、ERP待人工处理的客户数")
    private Integer unmatchedCustomerCount;

    @ApiModelProperty("ERP客户库容和单分管人规则是否校验通过")
    private Boolean ownerValidationPassed;
}
