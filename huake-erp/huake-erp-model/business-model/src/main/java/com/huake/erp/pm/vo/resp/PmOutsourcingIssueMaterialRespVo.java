package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 发料单物料详情返回
 *
 * @author heyangyang
 * @since 2025-08-22
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@ApiModel(value = "PmOutsourcingIssueMaterialRespVo", description = "生产发料单-物料信息")
public class PmOutsourcingIssueMaterialRespVo extends PmOutsourcingIssueMaterial implements Serializable {

    /**
     * 可用库存
     */
    @ApiModelProperty(name = "可用库存")
    private BigDecimal availableStock;

}
