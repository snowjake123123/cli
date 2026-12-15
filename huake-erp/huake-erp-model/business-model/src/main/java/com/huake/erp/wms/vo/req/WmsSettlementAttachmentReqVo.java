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
 * 物流结算单附件更新请求
 *
 * @author lwk
 * @since 2026-03-13
 */
@Getter
@Setter
@ApiModel(value = "WmsSettlementAttachmentReqVo", description = "物流结算单附件更新请求")
public class WmsSettlementAttachmentReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "结算单ID", required = true)
    @NotNull(message = "结算单ID不能为空")
    private Long settlementId;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;
}
