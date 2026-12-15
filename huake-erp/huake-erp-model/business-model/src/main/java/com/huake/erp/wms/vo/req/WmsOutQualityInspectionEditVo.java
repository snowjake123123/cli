package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 出库检验单基本信息保存
 *
 * @author heyangyang
 * @since 2023-04-27
 */
@Getter
@Setter
@ApiModel(value = "WmsOutQualityInspectionEditVo", description = "出库检验单基本信息保存")
public class WmsOutQualityInspectionEditVo implements Serializable {

    /**
     * 出库检验单id
     */
    @ApiModelProperty(value = "出库检验单id")
    @NotNull(groups = {UpdateGroup.class, ProcessSubmitGroup.class}, message = "{NotNull.WmsOutQualityInspectionEditVo.inspectionId}")
    private Long inspectionId;

    /**
     * 出库检验单备注
     */
    @ApiModelProperty(value = "出库检验单备注")
    @Size(max = 100, groups = {UpdateGroup.class}, message = "{Size.WmsOutQualityInspectionEditVo.orderRemarks}")
    private String orderRemarks;

    /**
     * 审核流程id(提交的时候必填)
     */
    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

}
