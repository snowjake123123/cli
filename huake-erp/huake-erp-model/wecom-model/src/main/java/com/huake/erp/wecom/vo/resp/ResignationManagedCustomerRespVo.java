package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 离职企微客户与ERP客户的交接展示记录。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@ApiModel("离职企微客户与ERP客户交接记录")
public class ResignationManagedCustomerRespVo {

    @ApiModelProperty("企微外部联系人镜像ID")
    private Long externalCustomerId;

    @ApiModelProperty("企微external_userid")
    private String externalUserId;

    @ApiModelProperty("交接方式：ERP_AND_WECOM双归属，WECOM_ONLY仅企微")
    private String handoverMode;

    @ApiModelProperty("有效关联的ERP客户数量")
    private Integer matchedCustomerCount;

    @ApiModelProperty("当前展示行对应的ERP客户，未匹配时为空")
    private List<ResignationManagedArchiveRespVo> matchedCustomers = new ArrayList<>();

    @ApiModelProperty("ERP客户ID")
    private Long customerId;

    @ApiModelProperty("ERP客户编码")
    private String customerCode;

    @ApiModelProperty("ERP客户名称")
    private String customerName;

    @ApiModelProperty("ERP客户简称")
    private String customerShortName;

    @ApiModelProperty("企微外部联系人名称")
    private String externalCustomerName;

    @ApiModelProperty("ERP客户状态")
    private Integer customerStatus;

    @ApiModelProperty("当前分管人名称，多个以逗号分隔")
    private String chargeUserNames;

    @ApiModelProperty("离职企微员工匹配的ERP用户ID，仅用于展示")
    private Long handoverSysUserId;

    @ApiModelProperty("离职企微员工匹配的ERP用户名称，仅用于展示")
    private String handoverSysUserName;

    @ApiModelProperty("主关联企微外部联系人数量")
    private Integer wecomExternalCustomerCount;

    @ApiModelProperty("主关联企微外部联系人")
    private List<ResignationManagedExternalCustomerRespVo> externalCustomers = new ArrayList<>();
}
