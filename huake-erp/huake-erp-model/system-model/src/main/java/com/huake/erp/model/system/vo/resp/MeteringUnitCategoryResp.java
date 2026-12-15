package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 计量单位类别响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-15
 */
@Getter
@Setter
@ToString
@ApiModel("计量单位类别响应实体类")
public class MeteringUnitCategoryResp implements Serializable {
    @Serial
    private static final long serialVersionUID = 8112531835266040410L;

    @ApiModelProperty("类别字典值")
    private String id;

    @ApiModelProperty("类别字典名称")
    private String name;

    @ApiModelProperty("计量单位集合")
    private List<SysMeteringUnitPageVo> meteringUnits;

}
