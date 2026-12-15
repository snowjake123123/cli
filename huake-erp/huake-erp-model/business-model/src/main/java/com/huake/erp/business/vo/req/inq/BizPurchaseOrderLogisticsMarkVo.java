package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 修改唛头信息
 *
 * @author heyangyang
 * @since 2026-03-03
 */

@Getter
@Setter
@ToString
@ApiModel(value = "BizPurchaseOrderLogisticsMarkVo", description = "修改唛头信息")
public class BizPurchaseOrderLogisticsMarkVo implements Serializable {

    @ApiModelProperty("版本id")
    @NotNull(message = "版本id不能为空")
    private Long versionId;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

}
