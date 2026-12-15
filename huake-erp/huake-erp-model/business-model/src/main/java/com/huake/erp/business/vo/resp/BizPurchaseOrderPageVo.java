package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.entity.BizOrderTransPlan;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 采购订单列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-16
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单列表响应实体类")
public class BizPurchaseOrderPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 7384354298964675864L;

    @ApiModelProperty("订单id")
    private Long orderId;

    @ApiModelProperty("版本号")
    private Integer version;

    @ApiModelProperty("合并后母单id")
    private Long masterOrderId;

    @ApiModelProperty("订单编号")
    private String orderCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("采购类型")
    private Integer purchaseType;

    @ApiModelProperty("单据状态  1:未完成，2：执行中，3：已完成，4：已作废")
    private Integer orderStatus;

    @ApiModelProperty("申请单状态 1未生成，2部分生成，3已生成")
    private Integer requestStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("厂家单号")
    private String factoryNum;

    @ApiModelProperty("联系人电话")
    private String contactNum;

    @ApiModelProperty("供货商编码")
    private String supplierCode;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("采购金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("单据来源类型；0：新增 1：内销 2：出口 -1:母单")
    private Integer saleOrderType;

    @ApiModelProperty("来源单据编号")
    private String sourceOrderCode;

    @ApiModelProperty("原制单人")
    private String sourceOrderBy;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
     * 付款状态：1已付款、2部分付款、3未付款、4无需付款。
     */
    @ApiModelProperty("付款状态：1已付款、2部分付款、3未付款、4无需付款")
    private Integer paymentStatus;

    @ApiModelProperty("入库状态")
    private Integer entryStatus;

    /**
     * 收票状态：1未收票、2部分收票、3已收票、4无需收票。
     */
    @ApiModelProperty("收票状态：1未收票、2部分收票、3已收票、4无需收票")
    private Integer invoiceStatus;

    @ApiModelProperty("销售单单据编号")
    private String saleOrderCode;

    @ApiModelProperty("销售单制单人")
    private String saleOrderBy;

    @ApiModelProperty("订单作废状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("是否工厂直发 true 是 false 否")
    private Boolean isFactoryDirect;

    @ApiModelProperty(value = "制单人id")
    private Long preparedBy;

    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    private Long cooperationBy;

    @ApiModelProperty("协作人")
    private String cooperationName;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("采购公司")
    private String companyName;

    @ApiModelProperty(value = "运输单号")
    private List<BizOrderTransPlan> transPlanList = new ArrayList<>();

    @ApiModelProperty(value = "跟单员id")
    private Long followerId;

    @ApiModelProperty(value = "跟单员id")
    private String followerName;

    @ApiModelProperty(value = "关键点标记 true 是 false 否")
    private Boolean isKeyPointMark;

    @ApiModelProperty("销售询价单主键id")
    private Long saleInquiryId;

    @ApiModelProperty("销售询价单号")
    private String saleSheetCode;

    @ApiModelProperty("采购询价单主键id")
    private Long purInquiryId;

    @ApiModelProperty("采购询价单编号")
    private String purSheetCode;
}
