package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 报关单证新增入参对象
 *
 * @author jiangzc
 * @since 2025-07-25
 */

@Getter
@Setter
@ToString
@ApiModel("新增报关单证 产品下拉列表")
public class WmsDeclarationDocumentCreateParamQueryVo extends PageVO implements Serializable {

    @ApiModelProperty("源单类型")
    @NotNull(message = "源单类型不能为空")
    private Integer sourceOrderType;

    @ApiModelProperty("源单Id")
    @NotNull(message = "源单Id不能为空")
    private Long sourceOrderId;

    @ApiModelProperty("选中的源单id")
    private Long selectedSaleOrderId;

    @ApiModelProperty("选中的源单编号")
    private Integer selectedSaleOrderType;

    @ApiModelProperty("源单状态")
    private List<Integer> orderStatus;

}
