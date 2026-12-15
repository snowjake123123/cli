package com.huake.erp.business.entity;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 订单运输方案
 *
 * @author heyangyang
 * @since 2023-05-23
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("biz_order_trans_plan")
@ApiModel(value = "BizOrderTransPlan对象", description = "订单运输方案")
public class BizOrderTransPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "卡片id")
    private Long cardId;
    /**
     * 运输方案 0: 客户地址 1：国内货代 2:国内仓储 3:客户代理人 4:物流收货地址 5:退货地址
     */
    @ApiModelProperty(value = "运输方案 0: 客户地址 1：国内货代 2:国内仓储 3:客户代理人 4:物流收货地址 5:退货地址")
    @TableField("transportation_mode_id")
    private Integer transportationModeId;

    /**
     * 收件单位
     */
    @ApiModelProperty(value = "收件单位")
    @TableField("recipient")
    private String recipient;

    /**
     * 收件人
     */
    @ApiModelProperty(value = "收件人")
    @TableField("addressee")
    private String addressee;

    /**
     * 收件人电话
     */
    @ApiModelProperty(value = "收件人电话")
    @TableField("receiving_number")
    private String receivingNumber;
    /**
     * 收件人邮箱
     */
    @ApiModelProperty(value = "收件人邮箱")
    @TableField("receiving_mail")
    private String receivingMail;

    /**
     * 收件地址
     */
    @ApiModelProperty(value = "收件地址")
    @TableField("receiving_address")
    private String receivingAddress;

    /**
     * 邮编
     */
    @ApiModelProperty(value = "邮编")
    @TableField("postal_code")
    private String postalCode;

    /**
     * 运输单号
     */
    @ApiModelProperty(value = "运输单号")
    @TableField("tracking_number")
    private String trackingNumber;

    /**
     * 运输方式id
     */
    @ApiModelProperty(value = "运输方式id")
    @TableField("transport_id")
    private Long transportId;

    /**
     * 运输方式名称
     */
    @ApiModelProperty(value = "运输方式中文名称")
    @TableField("transport_name")
    private String transportName;

    /**
     * 运输方式英文名称
     */
    @ApiModelProperty(value = "运输方式英文名称")
    @TableField("transport_en_name")
    private String transportEnName;

    /**
     * 承运商id
     */
    @ApiModelProperty(value = "承运商id")
    @TableField("carrier_id")
    private Long carrierId;

    /**
     * 承运商名称
     */
    @ApiModelProperty(value = "承运商名称")
    @TableField("carrier_name")
    private String carrierName;

    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人")
    @TableField("contact_person")
    private String contactPerson;

    /**
     * 联系电话
     */
    @ApiModelProperty(value = "联系电话")
    @TableField("contact_number")
    private String contactNumber;

    /**
     * 入仓日期
     */
    @ApiModelProperty(value = "入仓日期")
    @TableField("warehousing_date")
    private Date warehousingDate;

    /**
     * 到港日期
     */
    @ApiModelProperty(value = "到港日期")
    @TableField("arrival_date")
    private Date arrivalDate;

    /**
     * 币别id (出库单需要)
     */
    @ApiModelProperty(value = "币别id (出库单需要)")
    @TableField(value = "currency_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long currencyId;

    /**
     * 币别名称 (出库单需要)
     */
    @ApiModelProperty(value = "币别名称 (出库单需要)")
    @TableField("currency_name")
    private String currencyName;

    /**
     * 本位币结算金额
     */
    @ApiModelProperty(value = "本位币结算金额")
    @TableField("base_currency_amount")
    private BigDecimal baseCurrencyAmount;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @TableField("remark")
    private String remark;

    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人")
    @TableField("create_by")
    private Long createBy;

    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    /**
     * 结算方式id
     */
    @ApiModelProperty(value = "结算类型id (出库单需要)  调基础资料结算类型")
    @TableField(value = "settlement_method_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long settlementMethodId;

    /**
     * 结算方式名称
     */
    @ApiModelProperty(value = "结算类型名称 (出库单需要)  调基础资料结算类型")
    @TableField(value = "settlement_method_name", updateStrategy = FieldStrategy.ALWAYS)
    @Size(max = 100, message = "{Size.BizOrderTransPlan.settlementMethodName}")
    private String settlementMethodName;

    /**
     * 费用项目名称 调基础资料-费用项目
     */
    @ApiModelProperty(value = "费用项目名称 (出库单需要) 调基础资料-费用项目")
    @TableField(value = "cost_type_name", updateStrategy = FieldStrategy.ALWAYS)
    private String costTypeName;

    /**
     * 费用项目id 调基础资料-费用项目
     */
    @ApiModelProperty(value = "费用项目id (出库单需要) 调基础资料-费用项目")
    @TableField(value = "cost_type_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long costTypeId;

    /**
     * 费用金额
     */
    @ApiModelProperty(value = "费用金额 (出库单需要)")
    @TableField(value = "cost_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal costAmount;

    /**
     * 启用禁用， 默认启用
     */
    @ApiModelProperty(value = "启用禁用 true-启用(默认) false-禁用",
            notes = "加删除线，一般情况下是上游单据带过来的数据，如果当前单据有新增，则上游单据的被弃用")
    @TableField(exist = false)
    private Boolean isEnabled = true;

    @ApiModelProperty(value = "包裹id")
    @TableField(exist = false)
    private List<Long> parcelIds = new ArrayList<>();

    @ApiModelProperty(value = "包裹id", hidden = true)
    private String parcelIdStr;

    @TableField(exist = false)
    private String parcelStr;

    public List<Long> getParcelIds() {
        if (CollUtil.isNotEmpty(parcelIds)) {
            return parcelIds;
        }
        if (CharSequenceUtil.isBlank(parcelIdStr)) {
            return Collections.emptyList();
        }
        return Arrays.stream(parcelIdStr.split(",")).map(Long::parseLong).toList();
    }

    @Override
    public String toString() {
        return "BizOrderTransPlan{" +
                " transportationModeId=" + transportationModeId +
                ", recipient='" + recipient + '\'' +
                ", addressee='" + addressee + '\'' +
                ", receivingMail='" + receivingMail + '\'' +
                ", receivingNumber='" + receivingNumber + '\'' +
                ", receivingAddress='" + receivingAddress + '\'' +
                ", postalCode='" + postalCode + '\'' +
                ", transportId=" + transportId +
                ", transportName='" + transportName + '\'' +
                ", trackingNumber='" + trackingNumber + '\'' +
                ", carrierId=" + carrierId +
                ", carrierName='" + carrierName + '\'' +
                ", contactPerson='" + contactPerson + '\'' +
                ", contactNumber='" + contactNumber + '\'' +
                ", settlementMethodId=" + settlementMethodId +
                ", costTypeId=" + costTypeId +
                ", costAmount=" + costAmount +
                ", currencyId=" + currencyId +
                ", currencyName='" + currencyName + '\'' +
                ", remark='" + remark + '\'' +
                '}';
    }

    /**
     * 比较两个集合中的元素toString结果是否一致（忽略顺序）
     *
     * @param a 集合A
     * @param b 集合B
     * @return true-一致，false-不一致
     */
    public static boolean diffToStringsEqual(List<BizOrderTransPlan> a, List<BizOrderTransPlan> b) {
        // 处理null和大小不同的情况
        if (a == b) {
            return false;
        }
        if (a == null || b == null) {
            return true;
        }
        if (a.size() != b.size()) {
            return true;
        }
        // 转换为排序后的字符串列表
        List<String> listA = a.stream()
                .map(BizOrderTransPlan::toString)
                .sorted()
                .toList();

        List<String> listB = b.stream()
                .map(BizOrderTransPlan::toString)
                .sorted()
                .toList();
        // 比较排序后的列表
        return !listA.equals(listB);
    }
}
