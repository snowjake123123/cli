package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 企微离职交接中关联的ERP客户档案。
 *
 * @author sunxk
 * @since 2026-08-18
 */
@Data
@ApiModel("企微离职交接ERP客户档案")
public class ResignationManagedArchiveRespVo {
    @ApiModelProperty("ERP客户ID")
    private Long customerId;

    @ApiModelProperty("ERP客户编码")
    private String customerCode;

    @ApiModelProperty("ERP客户名称")
    private String customerName;

    @ApiModelProperty("ERP客户简称")
    private String customerShortName;

    @ApiModelProperty("ERP客户状态")
    private Integer customerStatus;

    @ApiModelProperty("当前分管人ID")
    private List<Long> chargeUserIds = new ArrayList<>();

    @ApiModelProperty("当前分管人名称")
    private List<String> chargeUserNames = new ArrayList<>();

    @ApiModelProperty("离职ERP用户是否为当前分管人")
    private Boolean departedUserIsOwner;

    @ApiModelProperty("企微客户与ERP客户的有效关联ID")
    private List<Long> relationIds = new ArrayList<>();

    @ApiModelProperty("ERP分管人处理状态")
    private Integer erpOwnerStatus;
}
