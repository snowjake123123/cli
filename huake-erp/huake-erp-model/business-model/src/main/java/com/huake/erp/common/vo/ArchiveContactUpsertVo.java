package com.huake.erp.common.vo;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 客户联系人新增、修改操作
 *
 * @author heyangyang
 * @since 2025-11-25
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ArchiveContactUpsertVo extends ArchiveUpsertJudgmentVo implements Serializable {


    @ApiModelProperty("联系人id")
    private Long archiveContactId;

    @ApiModelProperty("所属模块id")
    private Long moduleId;

    @ApiModelProperty("业务来源单据类型")
    private BizSourceBillTypeEnum sourceBillTypeEnum;

    public ArchiveContactUpsertVo(Long archiveContactId, Long moduleId, BizSourceBillTypeEnum sourceBillTypeEnum, OperateTypeEnum operateTypeEnum) {
        super(operateTypeEnum);
        this.archiveContactId = archiveContactId;
        this.moduleId = moduleId;
        this.sourceBillTypeEnum = sourceBillTypeEnum;
    }

}