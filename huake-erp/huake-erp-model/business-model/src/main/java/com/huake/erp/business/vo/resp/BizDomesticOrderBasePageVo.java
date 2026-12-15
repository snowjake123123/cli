package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 内销订单分页列表响应实体类
 *
 * @author jiangzc
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString
@ApiModel("内销订单分页列表响应实体类")
public class BizDomesticOrderBasePageVo {

    @ApiModelProperty(name = "主键id")
    private Long orderId;

    @ApiModelProperty("版本号")
    private Integer version;

    @ApiModelProperty(name = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(name = "单据编号")
    private String orderCode;

    @ApiModelProperty(name = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private Integer orderStatus;

    @ApiModelProperty(value = "销售类型 1 样品单 2 新签订单 3 复购订单 4 赠品单")
    private Integer saleType;

    @ApiModelProperty(name = "审核状态", notes = "-1 未提交，0-审核中，1-审核通过，2-审核驳回，3-异常关闭")
    private Integer processStatus;

    @ApiModelProperty(name = "客户Id")
    private Long customerId;

    @ApiModelProperty(name = "原始客户id")
    private Long originalCustomerId;

    @ApiModelProperty(name = "客户联系人Id")
    private String customerUserId;

    @ApiModelProperty(name = "客户编码")
    private String customerCode;

    @ApiModelProperty(name = "客户名称")
    private String customerName;

    @ApiModelProperty(name = "客户国家")
    private String customerCountryName;

    @ApiModelProperty(name = "客户城市")
    private String customerCity;

    @ApiModelProperty(name = "销售部门")
    private String saleDepartment;

    @ApiModelProperty(name = "制单人名称")
    private String preparedName;

    @ApiModelProperty(name = "创建人")
    private String createName;

    @ApiModelProperty(name = "协作人")
    private String cooperationName;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(name = "客户分管人")
    private String chargeUsers;

    private Long cooperationBy;


    private Long createBy;
    private Long preparedBy;

    @ApiModelProperty(name = "订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(name = "币别")
    private String currencyType;

    @ApiModelProperty(name = "交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty(name = "审核状态")
    private Integer approvalStatus;

    @ApiModelProperty(name = "收款状态")
    private Integer receiptStatus;

    @ApiModelProperty(name = "入库状态")
    private Integer warehousingStatus;

    @ApiModelProperty(name = "出运状态")
    private Integer shipmentStatus;

    @ApiModelProperty(name = "开票状态")
    private Integer invoicedStatus;

    @ApiModelProperty(name = "订单备注")
    private String remark;

    @ApiModelProperty(name = "本位币金额")
    private String baseCurrencyTotalOrderAmount;

    @ApiModelProperty(name = "赠品订单")
    private List<BizDomesticGiveawayPageVo> giveawayOrderBaseList;

    @ApiModelProperty(name = "订单所有产品总数")
    private BigDecimal orderProductCount;

    @ApiModelProperty(value = "是否工厂直发 true 是 false 否")
    private Boolean isFactoryDirect;

    @ApiModelProperty(value = "跟单员id")
    private Long followerId;

    @ApiModelProperty(value = "跟单员id")
    private String followerName;

    @ApiModelProperty(value = "待审核人")
    private String todoUser;
}
