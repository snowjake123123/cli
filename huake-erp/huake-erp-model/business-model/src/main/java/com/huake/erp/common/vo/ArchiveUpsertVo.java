package com.huake.erp.common.vo;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 档案新增、修改批量联系人的处理
 *
 * @author heyangyang
 * @since 2025-11-26
 */

@Getter
@Setter
public class ArchiveUpsertVo extends ArchiveUpsertJudgmentVo implements Serializable {

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据类型")
    private BizSourceBillTypeEnum sourceBillTypeEnum;

    @ApiModelProperty("异步操作上下文")
    private ArchiveOperateContext operateContext;

    public ArchiveUpsertVo(Long billId, BizSourceBillTypeEnum sourceBillTypeEnum, OperateTypeEnum operateTypeEnum) {
        super(operateTypeEnum);
        this.billId = billId;
        this.sourceBillTypeEnum = sourceBillTypeEnum;
    }

    public ArchiveUpsertVo(Long billId, BizSourceBillTypeEnum sourceBillTypeEnum, OperateTypeEnum operateTypeEnum,
                           ArchiveOperateContext operateContext) {
        this(billId, sourceBillTypeEnum, operateTypeEnum);
        this.operateContext = operateContext;
    }

}
