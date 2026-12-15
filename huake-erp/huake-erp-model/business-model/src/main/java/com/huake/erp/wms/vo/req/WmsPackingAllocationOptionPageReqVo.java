package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 拣配包装手工分配级联选项分页请求。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装手工分配级联选项分页请求")
public class WmsPackingAllocationOptionPageReqVo extends PageVO {

    @NotNull
    @ApiModelProperty("拣配包装单 ID")
    private Long packingId;
    @NotNull
    @ApiModelProperty("拣配包装产品行 ID")
    private Long packingProductId;
    @NotNull
    @ApiModelProperty("当前页签 SKU 产品 ID")
    private Long skuPdId;
    @NotBlank
    @ApiModelProperty("选项层级：WAREHOUSE、POSITION、SYSTEM_BATCH、EXTERNAL_BATCH")
    private String optionType;
    @ApiModelProperty("仓库 ID，仓位及以下层级必传")
    private Long warehouseId;
    @ApiModelProperty("仓位 ID，系统批次及以下层级必传")
    private Long positionId;
    @ApiModelProperty("系统批次号，外部批次层级定位所属系统批次；空值表示无系统批次库存")
    private String systemBatchNo;

    /**
     * 外部批次 ID，外部批次层级定位具体外部批次；-99 表示空外部批次。
     */
    @ApiModelProperty("外部批次 ID，外部批次层级定位具体外部批次；-99 表示空外部批次")
    private Long externalBatchId;
}
