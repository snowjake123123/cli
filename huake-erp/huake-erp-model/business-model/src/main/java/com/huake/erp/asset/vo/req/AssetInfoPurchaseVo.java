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
 * 资产档案采购信息入参（asset_info_purchase）
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoPurchaseVo", description = "资产档案采购信息入参")
public class AssetInfoPurchaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("采购人id")
    private Long purchaseUserId;

    @ApiModelProperty("采购人名称")
    private String purchaseUserName;

    @ApiModelProperty("采购部门id")
    private Long purchaseDeptId;

    @ApiModelProperty("采购部门名称")
    private String purchaseDeptName;

    @ApiModelProperty("供应商id")
    private Long supplierId;

    @ApiModelProperty("供应商名称快照")
    private String supplierName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系方式")
    private String contactPhone;

    @ApiModelProperty("采购渠道 1电子商城 2实体渠道 3其他")
    private Integer purchaseChannel;

    @ApiModelProperty("采购方式 1公开招标 2邀请招标 3询比 4竞价 5谈判 6直接采购")
    private Integer purchaseMethod;

    @ApiModelProperty("采购单价（后端不复算）")
    private BigDecimal purchasePrice;

    @ApiModelProperty("SN序列号（不做唯一性校验，空串按未填写）")
    private String sn;

    @ApiModelProperty("出厂日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date factoryDate;

    @ApiModelProperty("购置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purchaseDate;
}
