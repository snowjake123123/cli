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
import java.util.List;

/**
 * 报关委托书修改对象入参
 *
 * @author jiangzc
 * @since 2023-06-03
 */
@Getter
@Setter
@ToString
@ApiModel("报关委托书修改对象入参")
public class WmsDeclarationEntrustUpdateVo {

    @ApiModelProperty("报关委托书id")
    @NotNull(message = "{NotNull.WmsDeclarationEntrustUpdateVo.entrustId}")
    private Long entrustId;

    @ApiModelProperty("报关单号")
    private String entrustNumber;

    @ApiModelProperty("提运单号")
    private String waybillNumber;

    @ApiModelProperty(value = "打印模板")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("产品信息")
    @Valid
    private List<ProductEntrustRemark> products;

    /**
     * 报关委托书修改-产品信息对象入参
     *
     * @author jiangzc
     * @since 2023-06-03
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("报关委托书修改-产品信息对象入参")
    public static class ProductEntrustRemark {

        @ApiModelProperty("相关产品信息id")
        @NotNull(message = "{NotNull.ProductEntrustRemark.id}")
        private Long id;

        @ApiModelProperty("报关委托书产品备注")
        private String entrustRemark;
        /**
         * 海关编码
         */
        @ApiModelProperty(value = "海关编码")
        private String customsCode;

    }

}
