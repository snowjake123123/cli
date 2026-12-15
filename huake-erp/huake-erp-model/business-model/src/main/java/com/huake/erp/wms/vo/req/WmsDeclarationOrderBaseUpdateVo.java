package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 修改报关单基础信息入参对象
 *
 * @author jiangzc
 * @since 2023-05-29
 */
@Getter
@Setter
@ToString
@ApiModel("修改报关单基础信息入参对象")
public class WmsDeclarationOrderBaseUpdateVo {

    @ApiModelProperty("报关单id")
    @NotNull(message = "{NotNull.WmsDeclarationOrderBaseUpdateVo.orderId}")
    private Long orderId;

    @ApiModelProperty("报关类型 0 自主报关 1代理报关")
    private Integer declarationStatus;

    @ApiModelProperty("海关备案号")
    @NotNull(message = "{NotNull.WmsDeclarationOrderBaseUpdateVo.customsRecordNumber}")
    @Size(max = 25, message = "{Size.WmsDeclarationOrderBaseUpdateVo.customsRecordNumber}")
    private String customsRecordNumber;

    @ApiModelProperty("生产厂家")
    private String manufacturer;

    @ApiModelProperty("集装箱号")
    private String containerNumber;

    @ApiModelProperty("船名航次")
    private String voyageNumber;

    @ApiModelProperty("航班号")
    private String flightNumber;

    @ApiModelProperty("提运单号")
    private String waybillNumber;

    @ApiModelProperty("批准文号")
    private String approvalNumber;

    @ApiModelProperty("许可证号")
    private String licenseNumber;

    @ApiModelProperty("征免性质")
    @NotNull(message = "{NotNull.WmsDeclarationOrderBaseUpdateVo.exemptionNature}")
    private String exemptionNature;

    @ApiModelProperty("报关单页数")
    private Integer orderPages;

    @ApiModelProperty("包装种类")
    private String packagingType;

    @ApiModelProperty("件数")
    private String itemCount;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty(value = "打印模板")
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty("单证代码")
    private Integer documentCode;

    @ApiModelProperty("单证编号")
    private String documentNo;

    @ApiModelProperty("客户所在国家(贸易国)")
    private Long customerCountryId;

    @ApiModelProperty("客户所在国家(贸易国)")
    private String customerCountryName;

    @ApiModelProperty("合同编码")
    private String contractNo;

    @ApiModelProperty("随附单证及编号")
    private String attachedDocuments;

    @ApiModelProperty("毛重")
    private BigDecimal billGrossWeight;

    @ApiModelProperty("净重")
    private BigDecimal billNetWeight;

}
