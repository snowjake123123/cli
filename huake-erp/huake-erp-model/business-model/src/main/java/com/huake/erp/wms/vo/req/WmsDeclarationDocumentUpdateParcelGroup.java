package com.huake.erp.wms.vo.req;

import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 包裹组信息列表
 *
 * @author jiangzc
 * @since 2025-04-10
 */
@Setter
@Getter
@ToString
@ApiModel("报关单证修改-包裹组信息")
public class WmsDeclarationDocumentUpdateParcelGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = 867042876498315546L;

    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;

    @ApiModelProperty(value = "单证id")
    private Long documentId;

    @ApiModelProperty("包裹组编码")
    private String parcelGroupCode;

    @ApiModelProperty("相同包裹数")
    private Integer parcelGroupCopyNum;

    @ApiModelProperty("包装单位")
    private String parcelGroupUnitName;

    @ApiModelProperty("长")
    @NoFormatBigDecimal
    private BigDecimal length;

    @ApiModelProperty("宽")
    @NoFormatBigDecimal
    private BigDecimal width;

    @ApiModelProperty("高")
    @NoFormatBigDecimal
    private BigDecimal height;

    @ApiModelProperty("体积")
    private String volume;

    @ApiModelProperty("净重")
    @NoFormatBigDecimal
    private BigDecimal netWeight;

    @ApiModelProperty("毛重")
    @NoFormatBigDecimal
    private BigDecimal grossWeight;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty(value = "产品合并状态")
    private Boolean productMergedStatus;

    @ApiModelProperty("包裹组与产品关联对象")
    private List<WmsDeclarationDocumentUpdateParcelGroupRelation> relations;

}
