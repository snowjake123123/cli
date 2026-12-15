package com.huake.erp.pm.vo.req;


import com.huake.erp.pm.vo.resp.PmOutsourcingPackingParcelGroupRelationResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-22
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel("委外拣配单修改-包裹组信息表")
public class PmOutsourcingPackingParcelGroupUpsertVo implements Serializable {

    @ApiModelProperty("主键id")
    private Long parcelGroupId;

    @ApiModelProperty("委外拣配单id")
    private Long packingId;

    @ApiModelProperty("包裹组编码")
    private String parcelGroupCode;

    @ApiModelProperty("包装组单位")
    private String parcelGroupUnitName;

    @ApiModelProperty("相同包裹数")
    private Integer parcelGroupCopyNum;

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
    private List<PmOutsourcingPackingParcelGroupRelationResp> relations;

}
