package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 生产任务单新增-基本信息参数实体类
 *
 * @author jiangzc
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("生产任务单新增-基本信息参数实体类")
public class BizProductionOrderBaseAddVo {

    @ApiModelProperty(value = "主键")
    private Long id;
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
    private Date orderTime;

    /**
     * 生产状态;1未生产 2已生产 3部分生产
     */
    @ApiModelProperty(value = "生产状态", notes = "1未生产 2已生产 3部分生产")
    private Integer orderStatus;


    private Long instanceId;
    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;
    /**
     * 源单类型：1-内销订单, 2-出口订单
     */
    @ApiModelProperty(value = "源单类型：1-内销订单, 2-出口订单")
    private Integer sourceOrderType;
    /**
     * 源制单人id
     */
    @ApiModelProperty(value = "源制单人id")
    private Long sourcePreparedBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty(value = "源制单人名称")
    private String sourcePreparedName;
    /**
     * 生产单位
     */
    @ApiModelProperty(value = "生产单位")
    private String orgName;
    /**
     * 打印模板id
     */
    @ApiModelProperty(value = "打印模板id")
    private Long templateId;
    /**
     * 打印模板名称
     */
    @ApiModelProperty(value = "打印模板名称")
    private String templateName;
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
     * 预计交货日期
     */
    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;
    /**
     * 订单备注
     */
    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "费用合计")
    private BigDecimal totalCostAmount;

}
