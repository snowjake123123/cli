package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingOrder;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 生成出库单其他非拣配数据填充数据填充
 *
 * @author heyangyang
 * @since 2025-08-26
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingPackingDetailGenerateRespVo", description = "生成出库单其他非拣配数据填充数据填充")
public class PmOutsourcingPackingDetailGenerateRespVo extends PmOutsourcingPackingDetailRespVo implements Serializable {

    @ApiModelProperty("委外订单信息")
    private PmOutsourcingOrder pmOutsourcingOrder;

}
