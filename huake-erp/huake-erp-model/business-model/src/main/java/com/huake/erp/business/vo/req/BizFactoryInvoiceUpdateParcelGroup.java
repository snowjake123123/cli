package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizFactoryInvoiceParcelGroupRelation;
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
 * 工厂发货单-包裹信息列表
 *
 * @author kimi
 * @since 2024-07-02
 */
@Setter
@Getter
@ToString
@ApiModel("工厂发货单-包裹信息")
public class BizFactoryInvoiceUpdateParcelGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = -3621375837429821904L;

    @ApiModelProperty("主键id")
    private Long parcelGroupId;

    @ApiModelProperty("包裹编码")
    private String parcelGroupCode;

    @ApiModelProperty("包装单位")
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
    private BigDecimal volume;

    @ApiModelProperty("净重")
    private BigDecimal netWeight;

    @ApiModelProperty("毛重")
    private BigDecimal grossWeight;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("包裹与产品关联对象")
    private List<BizFactoryInvoiceParcelGroupRelation> relations;

}
