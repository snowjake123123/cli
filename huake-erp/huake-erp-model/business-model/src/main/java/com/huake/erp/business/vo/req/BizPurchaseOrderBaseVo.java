package com.huake.erp.business.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购订单基础信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单基础信息实体类（cu）")
public class BizPurchaseOrderBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -6234089489436919968L;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据id")
    private Long orderId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("采购类型")
    private Integer purchaseType;

    @ApiModelProperty("单据状态 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废")
    private Integer orderStatus;

    @ApiModelProperty("流程id")
    private Long instanceId;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("供货商id")
    @NotNull(message = "{NotNull.BizPurchaseOrderBaseVo.supplierId}")
    private Long supplierId;

    @ApiModelProperty("供货商编号")
    @NotBlank(message = "{NotBlank.BizPurchaseOrderBaseVo.supplierCode}")
    private String supplierCode;

    @ApiModelProperty("供货商名称")
    @NotBlank(message = "{NotBlank.BizPurchaseOrderBaseVo.supplierName}")
    private String supplierName;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系人电话")
    private String contactNum;

    @ApiModelProperty("厂家单号")
    private String factoryNum;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("打印模板id")
    private Long printTemplateId;

    @ApiModelProperty("打印模板名称")
    private String printTemplateName;

    @ApiModelProperty("产品金额合计")
    private BigDecimal totalProductAmount;

    @ApiModelProperty("费用金额合计")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal submitDateRate;

    @ApiModelProperty("签约地点")
    private String signPlace;

    @ApiModelProperty(value = "付款方式-中文释义")
    private String chineseInterpretation;

    @ApiModelProperty(value = "制单人id")
    @NotNull(message = "{NotNull.BizPurchaseOrderBaseVo.preparedBy}")
    private Long preparedBy;

    @ApiModelProperty(value = "制单人名称")
    @TableField(value = "prepared_name")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    @TableField(value = "cooperation_by")
    private Long cooperationBy;

    @ApiModelProperty("部门id")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("采购公司")
    private String companyName;

    @ApiModelProperty("销售单据id")
    private Long saleOrderId;

    @ApiModelProperty("销售单单据编号")
    private String saleOrderCode;

    @ApiModelProperty("销售单制单人id")
    private Long saleOrderCreateBy;

    @ApiModelProperty("销售单制单人名称")
    private String saleOrderBy;

    @ApiModelProperty("销售类型；0：新增 1：内销 2：出口 -1：合并单据（主单）")
    private Integer saleOrderType;

    @ApiModelProperty("来源单据id")
    private Long sourceOrderId;

    @ApiModelProperty("来源单据编号")
    private String sourceOrderCode;

    @ApiModelProperty("原制单人id")
    private Long sourceOrderCreateBy;

    @ApiModelProperty("原制单人")
    private String sourceOrderBy;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("跟单员id")
    private Long followerId;
}
