package com.huake.erp.product.vo.resp;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 销售选产品列表-Spu
 *
 * @author kimi
 * @since 2023-04-06
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SaleProductListResp")
public class SaleProductListResp extends BizCommonSpuSnapshotVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 648668394635820090L;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty("单据编号")
    private String orderCode;
    
    @ApiModelProperty("单据类型")
    private Integer orderType;
    
    @ApiModelProperty("单据ID")
    private Long orderId;
    
    @ApiModelProperty("单据状态")
    private Integer orderStatus;
    
    @ApiModelProperty("制单人")
    private String preparedName;
    
    @ApiModelProperty("历史产品快照id")
    private Long historySpuSnapshotId;
}
