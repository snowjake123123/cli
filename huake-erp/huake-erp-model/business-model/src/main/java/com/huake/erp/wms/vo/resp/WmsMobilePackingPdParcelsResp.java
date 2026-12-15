package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.vo.req.WmsProductParcelGroupRelation;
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
 * @author jiangzc
 * @since 2024-01-29
 */

@Getter
@Setter
@ToString
@ApiModel("指定产品的包裹信息")
public class WmsMobilePackingPdParcelsResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 4811254455381467626L;

    @ApiModelProperty("主键id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹编码")
    private String parcelGroupCode;

    @ApiModelProperty("相同包裹数")
    private String parcelGroupCopyNum;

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

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("包裹组与产品关联对象")
    private List<WmsProductParcelGroupRelation> relations;

}
