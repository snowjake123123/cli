package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmProductionReturnEntry;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 生产退料入库单表-vo类
 *
 * @author xiaokang
 * @since 2025-07-21
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class PmProductionReturnEntryVo extends PmProductionReturnEntry {

    @Serial
    private static final long serialVersionUID = 3923898159209256768L;

    /**
     * 源单类型名称，由服务端按 sourceBillType 翻译下发。
     */
    @ApiModelProperty("源单类型名称，可不传值")
    private String sourceBillTypeName;

    /**
     * 业务类型名称，由服务端按 entryType 翻译下发。
     */
    @ApiModelProperty(value = "业务类型名称,可不传", hidden = true)
    private String entryTypeName;

    /**
     * 详情下发时仓库当前是否启用仓位管理，取自 sys_warehouse.position_management 实时值，
     * 前端据此直接判断仓位是否可用，无需再调开关查询接口。
     */
    @ApiModelProperty("是否启用仓位管理")
    private Boolean positionManagementEnabled;

}
