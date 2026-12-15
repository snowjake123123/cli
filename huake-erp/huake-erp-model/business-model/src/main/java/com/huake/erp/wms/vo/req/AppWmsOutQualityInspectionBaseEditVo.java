package com.huake.erp.wms.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 出口检验单编辑数据
 *
 * @author jiangzc
 * @since 2024-01-31
 */
@Getter
@Setter
@ApiModel(value = "AppWmsOutQualityInspectionBaseEditVo", description = "手机端-出口检验单编辑数据")
public class AppWmsOutQualityInspectionBaseEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3609860500024013893L;

    @ApiModelProperty(value = "出库检验单id")
    @NotNull(message = "{NotNull.AppWmsOutQualityInspectionBaseEditVo.inspectionId}")
    private Long inspectionId;

    @ApiModelProperty(value = "出库检验单备注")
    private String orderRemarks;

    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

    @ApiModelProperty("产品信息")
    private List<AppWmsOutQualityInspectionProductEditVo> products;

    /**
     * 统一附件信息
     */
    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
