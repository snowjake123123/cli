package com.huake.erp.common.vo;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 批量恢复档案信息
 *
 * @author heyangyang
 * @since 2025-11-27
 */

@Getter
@Setter
public class ArchiveBatchRecoverUpsertVo implements Serializable {

    @ApiModelProperty("单据id")
    private List<Long> billIdList;

    @ApiModelProperty("单据类型")
    private BizSourceBillTypeEnum sourceBillTypeEnum;

    public ArchiveBatchRecoverUpsertVo(List<Long> billIdList, BizSourceBillTypeEnum sourceBillTypeEnum) {
        this.billIdList = billIdList;
        this.sourceBillTypeEnum = sourceBillTypeEnum;
    }

}
