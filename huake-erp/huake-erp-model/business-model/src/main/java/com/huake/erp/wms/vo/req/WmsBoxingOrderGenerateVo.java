package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 生成装箱单入参对象
 *
 * @author jiangzc
 * @since 2023-06-02
 */
@Getter
@Setter
@ToString
@ApiModel("生成装箱单入参对象")
public class WmsBoxingOrderGenerateVo {

    @ApiModelProperty("单据类型，自动获取当前单据名称")
    private String billType;

    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceContractId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceContractCode;

    @ApiModelProperty("合同编号")
    private String contractNo;
    /**
     * 交货日期
     */
    @ApiModelProperty("交货日期")
    private Date deliveryDate;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户所在国家
     */
    @ApiModelProperty("客户所在国家")
    private String customerCountryName;
    /**
     * 销售公司
     */
    @ApiModelProperty("销售公司")
    private String orgName;
    /**
     * 目的国
     */
    @ApiModelProperty("目的国")
    private String destinationCountry;
    /**
     * 目的港口
     */
    @ApiModelProperty("目的港口")
    private String destinationPort;
    /**
     * 装运港口
     */
    @ApiModelProperty("装运港口")
    private String shipmentPort;

    /**
     * 包装数量
     */
    @ApiModelProperty("包装数量")
    private Integer parcelCount;
    /**
     * 包装毛重
     */
    @ApiModelProperty("包装毛重")
    private BigDecimal grossWeight;
    /**
     * 包装净重
     */
    @ApiModelProperty("包装净重")
    private BigDecimal netWeight;

    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    private Integer formCommerce;

    @ApiModelProperty("贸易术语")
    private Integer tradeTerm;

    @ApiModelProperty("客户地址")
    private String crmAddress;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}
