package com.huake.erp.pm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 委外订单分页数据返回
 *
 * @author heyangyang
 * @since 2025-08-06
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PmOutsourcingOrderPageRespVo对象", description = "委外订单分页数据返回")
public class PmOutsourcingOrderPageRespVo extends PmOutsourcingOrder implements Serializable {

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;

    @ApiModelProperty(value = "创建人")
    private String createName;

    @ApiModelProperty("协作人名称")
    private String cooperationName;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
