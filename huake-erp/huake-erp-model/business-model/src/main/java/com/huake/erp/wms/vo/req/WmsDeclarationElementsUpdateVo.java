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
 * 申报要素修改对象入参
 *
 * @author jiangzc
 * @since 2023-06-05
 */
@Getter
@Setter
@ToString
@ApiModel("申报要素修改对象入参")
public class WmsDeclarationElementsUpdateVo {

    @ApiModelProperty("申报要素id")
    @NotNull(message = "{NotNull.WmsDeclarationElementsUpdateVo.elementsId}")
    private Long elementsId;

    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系人电话")
    private String contactPhone;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty(value = "打印模板")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long printTemplate;

    @ApiModelProperty(value = "打印模板名称")
    private String templateName;

    @ApiModelProperty("产品信息")
    @Valid
    private List<ProductElementsRemark> products;

    @ApiModelProperty("申报要素设置")
    private List<WmsDeclarationDocumentPdSettingInfo> pdSettings;

    /**
     * 申报要素修改-产品信息对象入参
     *
     * @author jiangzc
     * @since 2023-06-05
     */
    @Getter
    @Setter
    @ToString
    @ApiModel("申报要素书修改-产品信息对象入参")
    public static class ProductElementsRemark {

        @ApiModelProperty("相关产品信息id")
        @NotNull(message = "{NotNull.ProductElementsRemark.id}")
        private Long id;

        @ApiModelProperty("申报要素书产品备注")
        private String elementsRemark;

    }

}
