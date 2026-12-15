package com.huake.erp.wms.vo.req;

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
 * @since 2023-05-06
 */
@Setter
@Getter
@ToString
@ApiModel("拣配包装单修改-包裹组信息")
public class WmsPackingUpdateParcelGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = -3621375837429821904L;

    @ApiModelProperty("包裹组id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹组编码")
    private String parcelGroupCode;

    @ApiModelProperty("相同包裹数")
    private Integer parcelGroupCopyNum;

    @ApiModelProperty("包装单位")
    private String parcelGroupUnitName;

    @ApiModelProperty("长")
    private BigDecimal length;

    @ApiModelProperty("宽")
    private BigDecimal width;

    @ApiModelProperty("高")
    private BigDecimal height;

    @ApiModelProperty("体积")
    private String volume;

    @ApiModelProperty("净重")
    private BigDecimal netWeight;

    @ApiModelProperty("毛重")
    private BigDecimal grossWeight;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("包裹组与产品关联对象")
    private List<WmsProductParcelGroupRelation> relations;

}
