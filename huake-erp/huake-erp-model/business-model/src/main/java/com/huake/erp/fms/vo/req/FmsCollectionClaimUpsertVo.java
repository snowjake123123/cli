package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 收款认领单新增修改入参
 *
 * @author kimi
 * @since 2023-05-25
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "FmsCollectionClaimUpsertVo", description = "收款认领单新增修改入参")
public class FmsCollectionClaimUpsertVo {

    @ApiModelProperty("基础信息")
    @NotNull(message = "{NotNull.FmsCollectionClaimUpsertVo.collectionClaim}")
    private FmsCollectionClaimVo collectionClaim;

    @ApiModelProperty("关联订单")
    private List<FmsCollectionClaimRelate> relatedList;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
