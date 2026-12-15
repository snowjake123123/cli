package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 库存盘点计划相关联产品信息分页列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Getter
@Setter
@ToString
@ApiModel("库存盘点计划相关联产品信息分页列表响应实体类")
public class WmsCheckProductPageVo extends WmsProductCommonBase {
    @Serial
    private static final long serialVersionUID = 911545177593426712L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("账面总数量")
    private BigDecimal bookVolume;

    @ApiModelProperty("实盘总数量")
    private BigDecimal actualVolume;

    @ApiModelProperty("生产批次号")
    private String batchNo;

    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    @ApiModelProperty("产品分类名称")
    private String categoryCnName;

}
