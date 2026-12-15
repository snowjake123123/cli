package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

/**
 * 工厂发货单保存实体类
 *
 * @author jiangzc
 * @since 2023-04-03
 */

@Getter
@Setter
@ToString
@ApiModel("工厂发货单保存实体类")
public class BizFactoryInvoiceOrderSaveVo {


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
    @NotNull(message = "{NotNull.BizFactoryInvoiceOrderSaveVo.orderTime}")
    private Date orderTime;

    /**
     * 预计到货日期
     */
    @ApiModelProperty(value = "预计到货日期", notes = "默认当前日期")
    private Date expectArrivalTime;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    @NotNull(message = "{NotNull.BizFactoryInvoiceOrderSaveVo.sourceOrderId}")
    private Long sourceOrderId;

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    @NotBlank(message = "{NotBlank.BizFactoryInvoiceOrderSaveVo.sourceOrderCode}")
    private String sourceOrderCode;

    /**
     * 源单类型
     */
    @ApiModelProperty(value = "采购类型")
    private String purchaseTypeName;
    /**
     * 源单类型
     */
    @ApiModelProperty(value = "采购类型")
    private Integer purchaseType;

    /**
     * 源制单人id
     */
    @ApiModelProperty(value = "源制单人id")
    @NotNull(message = "{NotNull.BizFactoryInvoiceOrderSaveVo.sourcePreparedBy}")
    private Long sourcePreparedBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    @NotNull(message = "{NotNull.BizFactoryInvoiceOrderSaveVo.sourcePreparedName}")
    private String sourcePreparedName;
    /**
     * 供应商名称
     */
    @ApiModelProperty(value = "供应商名称")
    @NotBlank(message = "{NotBlank.BizFactoryInvoiceOrderSaveVo.supplierName}")
    private String supplierName;
    /**
     * 供应商id
     */
    @ApiModelProperty(value = "供应商id")
    private Long supplierId;
    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "0生成or编辑1")
    private Integer saveFlag;

    private Boolean isAutoCreate = false;
    /**
     * 制单人id
     */
    @ApiModelProperty(value = "制单人id")
    private Long preparedBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String preparedName;
    /**
     * 协作人id
     */
    @ApiModelProperty(value = "协作人id")
    private Long cooperationBy;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty(value = "运输方案")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty("包裹信息列表")
    @NotEmpty(message = "{NotEmpty.BizFactoryInvoiceOrderSaveVo.parcels}")
    private List<BizFactoryInvoiceUpdateParcelGroup> parcels;

    @ApiModelProperty("产品信息")
    @NotEmpty(message = "{NotEmpty.BizFactoryInvoiceOrderSaveVo.products}")
    private List<BizFactoryInvoiceProduct> products;

    @ApiModelProperty("附件列表")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("跟单员id")
    private Long followerId;
}
