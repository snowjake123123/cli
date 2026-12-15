package com.huake.erp.business.vo.req.purchase;

import com.huake.erp.business.entity.purchase.BizPurchaseOrderChange;
import com.huake.erp.business.entity.sale.BizSaleOrderChange;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

/**
 * 变更单入参Vo
 *
 * @author xiaokang
 * @since 2026-03-06
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class BizOrderChangeParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("变更单主键")
    private Long changeId;

    @ApiModelProperty("变更单编号")
    private String changeCode;

    @ApiModelProperty("关联的原订单ID")
    private Long sourceOrderId;

    @ApiModelProperty("关联的原单据Code")
    private String sourceOrderCode;

    @ApiModelProperty("关联的原类型")
    private Integer sourceOrderType;

    @ApiModelProperty("变更人ID")
    private Long preparedBy;

    @ApiModelProperty("变更人名字")
    private String preparedName;

    @ApiModelProperty
    private Set<WmsDeclarationDocumentsBase> deletedDocuments;

    @ApiModelProperty
    private Set<WmsDeclarationDocumentsBase> changedDocuments;


    public static BizOrderChangeParamVo convertByPurchase(BizPurchaseOrderChange change, Integer sourceOrderType) {
        BizOrderChangeParamVo param = new BizOrderChangeParamVo();
        param.setChangeId(change.getId());
        param.setChangeCode(change.getChangeCode());
        param.setSourceOrderId(change.getSourceOrderId());
        param.setSourceOrderType(sourceOrderType);
        param.setSourceOrderCode(change.getSourceOrderCode());
        param.setPreparedBy(change.getPreparedBy());
        param.setPreparedName(change.getPreparedName());
        return param;
    }

    public static BizOrderChangeParamVo convertBySale(BizSaleOrderChange change, Integer sourceOrderType) {
        BizOrderChangeParamVo param = new BizOrderChangeParamVo();
        param.setChangeId(change.getId());
        param.setChangeCode(change.getChangeCode());
        param.setSourceOrderId(change.getSourceOrderId());
        param.setSourceOrderType(sourceOrderType);
        param.setSourceOrderCode(change.getSourceOrderCode());
        param.setPreparedBy(change.getPreparedBy());
        param.setPreparedName(change.getPreparedName());
        param.setDeletedDocuments(new HashSet<>());
        param.setChangedDocuments(new HashSet<>());
        return param;
    }
}
