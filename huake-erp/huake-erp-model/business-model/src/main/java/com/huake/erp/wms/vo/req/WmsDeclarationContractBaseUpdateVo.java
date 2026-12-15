package com.huake.erp.wms.vo.req;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.model.base.validation.SubmitGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 修改报关合同基础信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-26
 */

@Getter
@Setter
@ToString
@ApiModel("修改报关合同基础信息入参对象")
public class WmsDeclarationContractBaseUpdateVo {

    /**
     * 合同id
     */
    @ApiModelProperty("合同id")
    @NotNull(message = "{NotNull.WmsDeclarationContractBaseUpdateVo.contractId}")
    private Long contractId;

    /**
     * 订单有效期
     */
    @ApiModelProperty("订单有效期")
    @NotNull(groups = {SubmitGroup.class}, message = "{NotNull.WmsDeclarationContractBaseUpdateVo.orderValidityPeriod}")
    private Date orderValidityPeriod;
    /**
     * 交货日期
     */
    @ApiModelProperty("交货日期")
    @NotNull(groups = {SubmitGroup.class}, message = "{NotNull.WmsDeclarationContractBaseUpdateVo.deliveryDate}")
    private Date deliveryDate;

    /**
     * 装运港口id
     */
    @ApiModelProperty("装运港口id")
    private Long shipmentPortId;
    /**
     * 装运港口
     */
    @ApiModelProperty("装运港口")
    private String shipmentPort;
    /**
     * 运输方式id
     */
    @ApiModelProperty("运输方式id")
    @NotNull(groups = {SubmitGroup.class}, message = "{NotNull.WmsDeclarationContractBaseUpdateVo.transportId}")
    private Long transportId;
    /**
     * 运输方式名称
     */
    @ApiModelProperty("运输方式名称")
    @NotNull(groups = {SubmitGroup.class}, message = "{NotNull.WmsDeclarationContractBaseUpdateVo.transportName}")
    private String transportName;

    /**
     * 信用证号
     */
    @ApiModelProperty("信用证号")
    private String creditCode;
    /**
     * 原产地
     */
    @ApiModelProperty("原产地")
    private String originPlace;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty(value = "打印模板")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty("合同编号")
    @NotNull(message = "{NotNull.WmsDeclarationContractBaseUpdateVo.contractNo}")
    private String contractNo;

    @ApiModelProperty("客户地址")
    private String customerAddress;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("目的港口")
    private String destinationPort;

    @ApiModelProperty("目的港口ID")
    private Long destinationPortId;

    @ApiModelProperty("选中的销售订单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty("选中的销售订单类型")
    private Integer selectedSaleType;

}
