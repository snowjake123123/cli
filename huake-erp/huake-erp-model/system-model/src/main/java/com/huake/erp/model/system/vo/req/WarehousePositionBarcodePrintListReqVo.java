package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 仓库/仓位位置条码打印列表请求。
 *
 * @author 杨海生
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("WarehousePositionBarcodePrintListReqVo")
public class WarehousePositionBarcodePrintListReqVo extends PageVO {

    @NotNull
    @ApiModelProperty(value = "条码对象类型：1 仓库 2 仓位", required = true)
    private Integer objectType;

    @NotEmpty
    @Size(max = 200)
    @ApiModelProperty(value = "勾选的仓库/仓位 ID，数量1~200、不得重复", required = true)
    private List<Long> objectIds;
}
