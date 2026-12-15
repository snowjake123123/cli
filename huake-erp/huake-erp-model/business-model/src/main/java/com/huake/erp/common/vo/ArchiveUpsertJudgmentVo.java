package com.huake.erp.common.vo;

import com.huake.erp.model.base.enums.OperateTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 新增、修改判断类
 *
 * @author heyangyang
 * @since 2025-11-26
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ArchiveUpsertJudgmentVo implements Serializable {

    @ApiModelProperty("操作类型 取值 : OperateTypeEnum")
    private OperateTypeEnum operateTypeEnum;

    public boolean isAddContact() {
        return OperateTypeEnum.ADD.getValue().equals(operateTypeEnum.getValue());
    }

    public boolean isUpdateContact() {
        return OperateTypeEnum.EDIT.getValue().equals(operateTypeEnum.getValue());
    }


}
