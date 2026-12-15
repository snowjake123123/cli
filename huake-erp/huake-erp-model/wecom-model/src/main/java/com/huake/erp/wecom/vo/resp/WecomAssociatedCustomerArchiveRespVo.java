package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 企微客户关联ERP客户档案概览。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
public class WecomAssociatedCustomerArchiveRespVo {

    @ApiModelProperty("主关联客户信息")
    private WecomPrimaryAssociatedCustomerRespVo primaryAssociatedCustomerInfo;

    @ApiModelProperty("主关联客户联系人数量")
    private Integer primaryAssociatedCustomerContactCount = 0;

    @ApiModelProperty("普通关联客户信息")
    private List<WecomGeneralAssociatedArchiveRespVo> generalAssociatedCustomerInfos = new ArrayList<>();
}
