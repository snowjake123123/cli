package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 出口检验单编辑数据
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Getter
@Setter
@ApiModel(value = "WmsOutQualityInspectionBaseEditVo", description = "出口检验单编辑数据")
public class WmsOutQualityInspectionBaseEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8816350841189066157L;

    /**
     * 出库检验单基础信息
     */
    @ApiModelProperty("出库检验单基础信息")
    @NotNull(groups = {UpdateGroup.class, ProcessSubmitGroup.class}, message = "{NotNull.WmsOutQualityInspectionBaseEditVo.inspection}")
    private @Valid WmsOutQualityInspectionEditVo inspection;

    /**
     * 出库检验单产品信息
     */
    @ApiModelProperty("出库检验单产品信息")
    private List<WmsOutQualityInspectionProductEditVo> products;

    /**
     * 附件信息统一
     */
    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
