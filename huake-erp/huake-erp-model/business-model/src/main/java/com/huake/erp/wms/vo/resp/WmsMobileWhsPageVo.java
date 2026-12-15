package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author wangkai
 * @since 2023-09-14
 */
@Setter
@Getter
@ToString
@ApiModel(value = "WmsMobileWhsPageVo", description = "库存余额")
public class WmsMobileWhsPageVo implements Serializable {


    @Serial
    private static final long serialVersionUID = -3514777715023723427L;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;
    private Long skuPdId;
    private String skuPdCode;

    @ApiModelProperty(value = "中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "仓库ID")
    private String whsId;

    @ApiModelProperty(value = "仓库名称")
    private String whsName;

    @ApiModelProperty(value = "仓库类型 1-标准 2-赠品 3-次品")
    private Integer whsType;

    @ApiModelProperty(value = "仓库类型名称")
    private String whsTypeName;

    @ApiModelProperty(value = "库存数量")
    private BigDecimal invCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "可用数量")
    private BigDecimal avlCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "冻结数量")
    private BigDecimal frzCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "锁定数量")
    private BigDecimal lockCount = BigDecimal.ZERO;

}
