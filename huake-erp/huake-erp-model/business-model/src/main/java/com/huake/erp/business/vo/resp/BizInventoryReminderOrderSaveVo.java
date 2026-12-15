package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizInventoryReminderProduct;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

/**
 * 入库提醒单保存实体类
 *
 * @author
 * @since 2025-04-09
 */

@Getter
@Setter
@ToString
@ApiModel("入库提醒单保存实体类")
public class BizInventoryReminderOrderSaveVo {


    @ApiModelProperty(value = "主键id")
    private Long noticeId;
    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(message = "{NotNull.BizInventoryReminderOrderSaveVo.orderTime}")
    private Date orderTime;

    /**
     * 预计到货日期
     */
    @ApiModelProperty(value = "预计到货日期", notes = "默认当前日期")
    private Date expectArrivalTime;

    /**
     * 承运商id
     */
    @ApiModelProperty(value = "承运商id", notes = "调去系统供应商档案")
    private Long carrierId;

    /**
     * 承运商名称
     */
    @ApiModelProperty(value = "承运商名称", notes = "可自己填写")
    private String carrierName;

    /**
     * 运输方式
     */
    @ApiModelProperty(value = "运输方式", notes = "调取基础资料-运输方案")
    private String transportMode;

    /**
     * 物流单号
     */
    @ApiModelProperty(value = "物流单号")
    private String logisticsNum;

    /**
     * 仓库接收人id
     */
    @ApiModelProperty(value = "仓库接收人id", notes = "自动检索员工名录")
    private String recipientId;

    /**
     * 消息提醒接收人id
     */
    private List<Long> recipientMessageId;
    /**
     * 仓库接收人名称
     */
    @ApiModelProperty(value = "仓库接收人名称")
    private String recipientName;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    @NotNull(message = "{NotNull.BizInventoryReminderOrderSaveVo.sourceOrderId}")
    private Long sourceOrderId;

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    @NotBlank(message = "{NotBlank.BizInventoryReminderOrderSaveVo.sourceOrderCode}")
    private String sourceOrderCode;

    /**
     * 源单类型
     */
    @ApiModelProperty(value = "采购类型")
    private String purchaseTypeName;
    private Integer purchaseType;

    /**
     * 源制单人id
     */
    @ApiModelProperty(value = "源制单人id")
    @NotNull(message = "{NotNull.BizInventoryReminderOrderSaveVo.sourcePreparedBy}")
    private Long sourcePreparedBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    @NotNull(message = "{NotNull.BizInventoryReminderOrderSaveVo.sourcePreparedName}")
    private String sourcePreparedName;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;
    /**
     * 供应商名称
     */
    @ApiModelProperty(value = "供应商名称")
    @NotBlank(message = "{NotBlank.BizInventoryReminderOrderSaveVo.supplierName}")
    private String supplierName;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "0生成or编辑1")
    private Integer saveFlag;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty(value = "运输方案")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty("产品信息")
    private List<BizInventoryReminderProduct> products;

    private Boolean isAutoCreate = false;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;
    /**
     * 协作人id
     */
    @ApiModelProperty("协作人id")
    private Long cooperationBy;

    @ApiModelProperty("跟单员id")
    private Long followerId;

}
