package com.huake.erp.business.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 内销订单基础信息新增实体类
 *
 * @author jiangzc
 * @since 2023-03-06
 */

@Getter
@Setter
@ToString
@ApiModel("内销订单基础信息新增实体类")
public class BizDomesticOrderBaseAdd {

    @ApiModelProperty(value = "主键id")
    private Long orderId;

    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizDomesticOrderBaseAdd.orderDate}")
    private Date orderDate;

    @ApiModelProperty(value = "单据状态", notes = "0已完成 1未完成 2执行中 3已作废")
    private Integer orderStatus;

    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

    @ApiModelProperty(value = "审核状态")
    private Integer flowStatus;

    @ApiModelProperty(value = "销售类型")
    private Integer saleType;

    @ApiModelProperty(value = "客户id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizDomesticOrderBaseAdd.customerId}")
    private Long customerId;

    @ApiModelProperty(value = "客户编码")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizDomesticOrderBaseAdd.customerCode}")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizDomesticOrderBaseAdd.customerName}")
    private String customerName;

    @ApiModelProperty(value = "客户城市")
    private String customerCity;

    @ApiModelProperty(value = "联系人Id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizDomesticOrderBaseAdd.customerUserId}")
    private Long customerUserId;

    @ApiModelProperty(value = "联系人")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizDomesticOrderBaseAdd.customerUser}")
    private String customerUser;

    @ApiModelProperty(value = "联系电话")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizDomesticOrderBaseAdd.customerNumber}")
    private String customerNumber;

    @ApiModelProperty(value = "客户订单号")
    private String customerOrderNumber;

    @ApiModelProperty(value = "是否工厂直发 true 是 false 否", hidden = true)
    private Boolean isFactoryDirect;

    @ApiModelProperty(value = "订单有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizDomesticOrderBaseAdd.validityPeriod}")
    private Date validityPeriod;

    @ApiModelProperty(value = "中间商id")
    private Long middlemanId;

    @ApiModelProperty(value = "中间商名称")
    private String middlemanName;

    @ApiModelProperty(value = "币别id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.BizDomesticOrderBaseAdd.currencyTypeId}")
    private Long currencyTypeId;

    @ApiModelProperty(value = "币别")
    @NotBlank(groups = {UpdateGroup.class}, message = "{NotBlank.BizDomesticOrderBaseAdd.currencyType}")
    private String currencyType;

    @ApiModelProperty(value = "销售公司Id")
    private Long saleCompanyId;

    @ApiModelProperty(value = "销售公司")
    private String saleCompany;

    @ApiModelProperty(value = "销售部门Id")
    private Long saleDepartmentId;

    @ApiModelProperty(value = "销售部门")
    private String saleDepartment;

    @ApiModelProperty(value = "制单人")
    private Long preparedBy;

    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    @ApiModelProperty(value = "协作人")
    private Long cooperationBy;

    @ApiModelProperty(value = "跟单员id")
    private Long followerId;

    @ApiModelProperty(value = "创建人")
    private Long createBy;

    @ApiModelProperty(value = "打印模板")
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "来源", notes = " 0新建 1生成")
    private Integer source;

    @ApiModelProperty(value = "付款方式-中文释义")
    @TableField(value = "chinese_interpretation")
    private String chineseInterpretation;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shipmentDate;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal submitDateRate;

    @ApiModelProperty(value = "是否暂存")
    private Boolean isTemp;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "签约地点")
    private String contractPlace;

    @ApiModelProperty("运输方式id")
    private Long shippingTypeId;

    @ApiModelProperty("运输方式中文名称")
    private String shippingTypeName;

    @ApiModelProperty("产品金额合计")
    private BigDecimal totalProductAmount;

    @ApiModelProperty("费用金额合计")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

}
