package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString
@ApiModel("生产任务单详情返回对象")
public class BizProductionOrderDetailRespVo extends PrintModel {

    @ApiModelProperty("生产任务单-基础信息列表")
    BizProductionOrderBaseDetailRespVo baseDetail;

    @ApiModelProperty("生产任务单-产品信息列表")
    List<BizProductionOrderProduct> products;

    @ApiModelProperty("生产任务单-物料信息列表")
    List<BizProductionMaterialRespVo> materials;

    @ApiModelProperty("生产任务单-费用信息")
    private List<BizCost> costs;

    @ApiModelProperty("生产任务单-附件列表")
    List<BizFileResp> attachments;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
