package com.huake.erp.wms.vo.req;


import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * 手机端库存操作记录 - 入参
 *
 * @author jiangzc
 * @since 2024-01-17
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsMobileInvQueryRecordReq", description = "手机端库存操作记录 - 入参")
public class WmsMobileInvQueryRecordReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 7727924609541444703L;

    @ApiModelProperty(value = "产品SkuPdId")
    @NotNull
    private Long skuPdId;

    @ApiModelProperty(value = "仓库Id")
    @NotNull
    private Long whsId;

    @ApiModelProperty(value = "操作类型：1-入库，5-出库")
    private List<Integer> typeList;

    private List<Integer> orderTypes;


}
