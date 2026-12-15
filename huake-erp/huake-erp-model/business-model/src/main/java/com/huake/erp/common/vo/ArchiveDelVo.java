package com.huake.erp.common.vo;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 档案删除数据
 *
 * @author heyangyang
 * @since 2025-11-25
 */

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ArchiveDelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7371516701746337207L;

    @ApiModelProperty("要删除的主键id")
    private List<Long> billIdList;

    @ApiModelProperty("要删除的类型")
    private BizSourceBillTypeEnum billTypeEnum;
}
