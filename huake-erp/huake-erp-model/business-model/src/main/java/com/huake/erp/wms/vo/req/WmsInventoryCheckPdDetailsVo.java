package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 盘点单产品盘点结果详情参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-06
 */
@Getter
@Setter
@ToString
@ApiModel("盘点单产品盘点结果详情参数实体类")
public class WmsInventoryCheckPdDetailsVo implements Serializable {
    private static final long serialVersionUID = -4071065834717044889L;

    /**
     * 产品信息主键id
     */
    @ApiModelProperty("产品信息主键id")
    private Long id;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 盘点单id
     */
    @NotNull(message = "{NotNull.WmsInventoryCheckPdDetailsVo.checkId}")
    @ApiModelProperty("盘点单id")
    private Long checkId;
    /**
     * 盘点结果详情集合
     */
    @Valid
    @ApiModelProperty("盘点结果详情集合")
    private List<WmsInventoryCheckPdDetails> checkPdDetails;

}
