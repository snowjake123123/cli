package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 产品档案批量修改 入参
 *
 * @author jiangzc
 * @since 2023-02-08
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductModifyFieldParam extends ProductPageSelVo {

    /**
     * id主键的集合
     */
    @ApiModelProperty("主键id")
    @NotNull(message = "{NotNull.ProductModifyFieldParam.productModifyFieldList}")
    @Size(min = 1, message = "{Size.ProductModifyFieldParam.productModifyFieldList}")
    private List<ProductModifyFieldVo> productModifyFieldList;

    /**
     * 批量修改范围类型type
     */
    @ApiModelProperty(value = "1修改勾选，2修改全部")
    @FieldName(value = "批量修改范围", plateName = PlateNameEnum.DETAIL)
    private Integer productModifyFieldType;

}
