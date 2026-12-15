package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author huixiao.song
 * @date 2024-10-14
 * @desc 品牌漏斗展示信息
 */
@Data
@ApiModel(value = "品牌漏斗展示信息")
public class SysBrandFunnelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1051290669847075274L;

    @ApiModelProperty("品牌ID")
    private Long brandId;

    @ApiModelProperty("品牌名称【中文】")
    private String brandNameCn;
}
