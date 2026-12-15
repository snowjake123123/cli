package com.huake.erp.asset.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 资产采购单头表入参
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetPurchaseOrderBaseVo", description = "资产采购单头表入参")
public class AssetPurchaseOrderBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("采购单id，新增不传，修改/提交必填")
    private Long purchaseOrderId;

    @ApiModelProperty("采购单号，不传=后端取号，传=自定义（租户+组织内唯一）")
    private String billCode;

    @ApiModelProperty("单据日期，新增不传由后端补当天；已有值不参与编辑，只读")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("制单人id，不传取当前登录人")
    private Long preparedBy;

    @ApiModelProperty("制单人姓名，不传取当前登录人")
    private String preparedName;

    @ApiModelProperty("制单人部门id（前端选人组件带出；后端不猜登录人部门，一人可属多部门）")
    private Long preparedDeptId;

    @ApiModelProperty("制单人部门名称")
    private String preparedDeptName;

    @ApiModelProperty("需求人id")
    private Long requireUserId;

    @ApiModelProperty("需求人姓名")
    private String requireUserName;

    @ApiModelProperty("需求人部门id")
    private Long requireDeptId;

    @ApiModelProperty("需求人部门名称")
    private String requireDeptName;

    @ApiModelProperty("期望到货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectArrivalDate;

    @ApiModelProperty("订单总额（前端算好直传，后端不复算）")
    private BigDecimal totalAmount;

    @ApiModelProperty("供应商id")
    private Long supplierId;

    @ApiModelProperty("供应商名称")
    private String supplierName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系方式")
    private String contactPhone;

    @ApiModelProperty("采购渠道 1电子商城 2实体渠道 3其他")
    private Integer purchaseChannel;

    @ApiModelProperty("采购方式 1公开招标 2邀请招标 3询比 4竞价 5谈判 6直接采购")
    private Integer purchaseMethod;

    @ApiModelProperty("紧急程度 1正常 2加急 3非常紧急")
    private Integer urgency;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("审批流模型id（前端流程选择组件回传；未部署审批流时提交会被拦截）")
    private Long instanceId;
}
