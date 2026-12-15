package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;


/**
 * 产品历史快照查询参数对象
 *
 * @author kimi
 * @since 2025-08-11
 **/
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "产品历史快照查询参数对象", value = "BizSaleProductHistoryReqVo")
public class BizSaleProductHistoryReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -2688369690511205088L;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("产品id，单产品时传参")
    private Long pdId;
    
    @ApiModelProperty("类型：0最新1历史，单产品时传参")
    private Integer type;
    
    @ApiModelProperty("产品ids,批量选产品保存时调用")
    private List<Long> pdIds;
    
    @ApiModelProperty("单据状态:  2 执行中 3 已完成 ")
    private List<Integer> orderStatusList;
    
    @ApiModelProperty("单据类型")
    private List<Integer> orderTypeList;

    /**
     * 单据日期排序0 降序  1升序
     */
    @ApiModelProperty(value = "单据日期排序 0 降序  1升序")
    private Integer orderDateSort;
}
