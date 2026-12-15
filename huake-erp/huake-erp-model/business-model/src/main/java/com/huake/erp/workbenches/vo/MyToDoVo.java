package com.huake.erp.workbenches.vo;

import cn.hutool.core.util.ReflectUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Arrays;
import java.util.Objects;

/**
 * 我的待办事项
 *
 * @author xiaokang
 * @since 2023-06-27
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MyToDoVo", description = "我的待办事项 VO")
public class MyToDoVo {

    @ApiModelProperty("待采购订单")
    private Integer purchaseNum;

    @ApiModelProperty("待生产订单")
    private Integer productionNum;
    /**
     * 待处理邮件
     */
    @ApiModelProperty("待生产订单")
    private Integer mail;
    /**
     * 待处理询价
     */
    @ApiModelProperty("待处理询价")
    private Integer followInquiry;
    /**
     * 待处理任务
     */
    @ApiModelProperty("待处理任务")
    private Integer task;
    /**
     * 待处理售后
     */
    @ApiModelProperty("待处理售后")
    private Integer afterSale;
    /**
     * 待审核单据
     */
    @ApiModelProperty("待审核单据")
    private Integer approval;
    /**
     * 待参加会议
     */
    @ApiModelProperty("待参加会议")
    private Integer meeting;
    /**
     * 待询盘
     */
    @ApiModelProperty("待询盘")
    private Integer waitInquiry;
    /**
     * 待处理线索
     */
    @ApiModelProperty("待处理线索")
    private Integer waitClue;
    /**
     * 待分配客户
     */
    @ApiModelProperty("待分配客户")
    private Integer assignCustomers;


    /**
     * 待跟进客户
     */
    @ApiModelProperty("待跟进客户")
    private Integer followCustomer;
    /**
     * 待询价客户
     */
    @ApiModelProperty("待询价客户")
    private Integer inquiryCustomer;
    /**
     * 待报价客户
     */
    @ApiModelProperty("待报价客户")
    private Integer quoteCustomer;
    /**
     * 待入库质检
     */
    @ApiModelProperty("待入库质检")
    private Integer inQualityNum;
    /**
     * 待出库质检
     */
    @ApiModelProperty("待出库质检")
    private Integer outQualityNum;

    /**
     * 待发货单据
     */
    @ApiModelProperty("待发货单据")
    private Integer invoiceNum;
    /**
     * 待制单
     */
    @ApiModelProperty("待制单")
    private Integer prepare;
    /**
     * 待结算
     */
    @ApiModelProperty("待结算")
    private Integer settlementNum;


    /**
     * 待入库
     */

    @ApiModelProperty("待入库")
    private Integer waitEntryNum;
    /**
     * 待出库
     */
    @ApiModelProperty("待出库")
    private Integer waitOutboundNum;
    /**
     * 待拣配
     */
    @ApiModelProperty("待拣配")
    private Integer packingNum;


    /**
     * 待收款
     */

    @ApiModelProperty("待收款")
    private Integer collectionNum;
    /**
     * 待开票
     */
    @ApiModelProperty("待开票")
    private Integer outputInvoiceNum;
    /**
     * 待付款
     */
    @ApiModelProperty("待付款")
    private Integer paymentNum;
    /**
     * 待收票
     */
    @ApiModelProperty("待收票")
    private Integer inputInvoiceNum;

    /**
     * 获取待办总和
     *
     * @return 待办总和
     */
    public Integer getSum() {
        Object[] fieldsValue = ReflectUtil.getFieldsValue(this);
        Integer[] toDoNumVal = Arrays.stream(fieldsValue)
                .map(Integer.class::cast)
                .toArray(Integer[]::new);
        return Arrays.stream(toDoNumVal).filter(Objects::nonNull).reduce(NumberConstants.INTEGER_ZERO, Integer::sum);
    }
}

