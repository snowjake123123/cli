package com.huake.erp.wms.vo.req;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

/**
 * 商业发票修改对象入参
 *
 * @author jiangzc
 * @since 2023-05-31
 */
@Getter
@Setter
@ToString
@ApiModel("商业发票修改对象入参")
public class WmsCommercialInvoiceUpdateVo {

    @ApiModelProperty("发票id")
    @NotNull(message = "{NotNull.WmsCommercialInvoiceUpdateVo.invoiceId}")
    private Long invoiceId;

    @ApiModelProperty("发票号码")
    @NotNull(message = "{NotNull.WmsCommercialInvoiceUpdateVo.invoiceNumber}")
    private String invoiceNumber;

    @ApiModelProperty("发票日期")
    @NotNull(message = "{NotNull.WmsCommercialInvoiceUpdateVo.invoiceDate}")
    private Date invoiceDate;

    @ApiModelProperty("信用证号")
    private String creditCode;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty(value = "打印模板")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty("产品信息")
    @Valid
    private List<ProductInvoiceRemark> products;

    /**
     * 商业发票修改-产品信息对象入参
     *
     * @author jiangzc
     * @since 2023-05-31
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("商业发票修改-产品信息对象入参")
    public static class ProductInvoiceRemark {

        @ApiModelProperty("相关产品信息id")
        private Long id;

        @ApiModelProperty("商业发票产品备注")
        private String invoiceRemark;

    }
}
