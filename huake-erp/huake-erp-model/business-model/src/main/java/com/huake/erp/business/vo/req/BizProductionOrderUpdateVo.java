package com.huake.erp.business.vo.req;

import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.model.base.model.ValidModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;

/**
 * 生产任务单新增参数实体类
 *
 * @author jiangzc
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("生产任务单新增参数实体类")
public class BizProductionOrderUpdateVo extends ValidModel {

    @ApiModelProperty("是否为暂存")
    private Boolean isTemp = Boolean.TRUE;

    @ApiModelProperty("基本信息参数")
    @Valid
    private BizProductionOrderBaseUpdateVo base;

    @Valid
    @ApiModelProperty("产品信息列表")
    @NotEmpty(message = "{NotEmpty.BizProductionOrderUpdateVo.productList}")
    private List<BizProductionOrderProductUpdateVo> productList;

    @ApiModelProperty("生产任务单-物料信息")
    private List<BizProductionMaterialUpdateVo> materialList;

    @ApiModelProperty("生产任务单-费用信息")
    private BizCostManageVo cost;

    @ApiModelProperty("附件列表")
    private List<BizFileReq> fileReq;
    
    @ApiModelProperty("标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
