package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdInfoInventory;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 其他信息
 *
 * @author heyangyang
 * @since 2023-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class PdInfoInventoryRespVo extends PdInfoInventory implements Serializable {

    /**
     * 默认仓库
     */
    @ApiModelProperty(value = "默认仓库")
    private String warehouseName;

}
