package com.huake.erp.wms.vo.req;


import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.wms.enums.WmsInvSourceEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 库存余额 - 入参
 *
 * @author wangkai
 * @since 2023-04-06
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "wmsInvQueryReq", description = "库存余额 - 入参")
public class WmsInvQueryReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 4928838570687276070L;

    @ApiModelProperty(value = "虚拟ID，仅在库存余额导出所选时使用")
    private List<String> vtIdList;

    @ApiModelProperty(value = "产品SKUID")
    private Long skuPdId;

    @ApiModelProperty(value = "产品SKUIDS")
    private List<Long> skuPdIds;

    @ApiModelProperty(value = "仓库ID")
    private List<Long> whsIdList;

    @ApiModelProperty(value = "仓库类型 1标准 2赠品 3次品")
    private List<Integer> whsTypeList;
    
    @ApiModelProperty(value = "是否显示0库存")
    private Boolean isShowZero;

    /**
     * @see WmsInvSourceEnum
     */
    @ApiModelProperty(value = "库存来源")
    private Integer sourceType;

    @JsonIgnore
    private Long tenantId;
    
    @ApiModelProperty("冻结数量排序，0倒序1正序")
    private Integer frzCountSort;
    
    @ApiModelProperty("剩余库存数量排序，0倒序1正序")
    private Integer invCountSort;
    
    @ApiModelProperty("可用库存排序，0倒序1正序")
    private Integer avlCountSort;
}
