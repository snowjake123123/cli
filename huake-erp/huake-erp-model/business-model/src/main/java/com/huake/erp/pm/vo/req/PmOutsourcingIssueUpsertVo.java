package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmOutsourcingIssue;
import com.huake.erp.pm.entity.PmOutsourcingIssueMaterial;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 发料单新增/修改数据
 *
 * @author heyangyang
 * @since 2025-08-20
 */

@Getter
@Setter
public class PmOutsourcingIssueUpsertVo implements Serializable {

    @ApiModelProperty("发料单")
    @NotNull(message = "{NotNull.PmOutsourcingIssueUpsertVo.issue}")
    @Valid
    private PmOutsourcingIssue issue;

    @ApiModelProperty("发料单-产品信息")
    @NotNull(message = "{NotNull.PmOutsourcingIssueUpsertVo.issueMaterialList}")
    @Valid
    private List<PmOutsourcingIssueMaterial> issueMaterialList;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
