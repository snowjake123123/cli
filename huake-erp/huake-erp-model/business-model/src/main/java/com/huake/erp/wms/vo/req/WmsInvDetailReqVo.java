package com.huake.erp.wms.vo.req;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Set;

/**
 * 入库单价重置入参
 *
 * @author kimi
 * @since 2024-05-13
 **/
@Setter
@Getter
@ToString
public class WmsInvDetailReqVo extends PageVO {
    @ApiModelProperty(value = "产品SKUID")
    @NotNull(message = "{NotNull.WmsInvDetailReqVo.skuPdId}")
    private Long skuPdId;

    @ApiModelProperty(value = "仓库ID")
    @NotEmpty(message = "{NotEmpty.WmsInvDetailReqVo.whsIdList}")
    private List<Long> whsIdList;

    @ApiModelProperty(value = "库存ID集合", hidden = true)
    @JsonIgnore
    private List<Long> invIdList;

    @ApiModelProperty(hidden = true)
    private Long orgId;
    
    @ApiModelProperty("库存类型 0库存 1冻结")
    private Integer invType;
    
    @ApiModelProperty("单据状态漏斗")
    private List<Integer> orderStatusList;
    
    @ApiModelProperty("单据类型漏斗")
    private Set<Integer> orderTypeList;
    
    @ApiModelProperty("制单人漏斗")
    private List<Long> preparedList;
    
    @ApiModelProperty("冻结数量排序，0倒序1正序")
    private Integer frzCountSort;
    
    @ApiModelProperty("剩余库存数量排序，0倒序1正序")
    private Integer invCountSort;
    
    @ApiModelProperty("单据日期排序，0倒序1正序")
    private Integer orderDateSort;
}
