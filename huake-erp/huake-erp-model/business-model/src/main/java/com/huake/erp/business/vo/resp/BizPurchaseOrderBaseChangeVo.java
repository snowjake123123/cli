package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 采购变更单基本信息
 *
 * @author 杨海生
 * @since 2026-3-2
 */
@Getter
@Setter
public class BizPurchaseOrderBaseChangeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("变更单主键")
    private Long id;

    @ApiModelProperty("单据编号")
    private String changeCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date changeTime;

    @ApiModelProperty("单据状态（1-未完成，2-执行中，3-已完成）")
    private Integer orderStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("变更理由")
    private String changeReason;

    @ApiModelProperty("制单人")
    private Long preparedBy;

    @ApiModelProperty("变更人名字")
    private String preparedName;

    @ApiModelProperty("操作权限（1-只读,2-修改")
    private Boolean operatePermission;

    @ApiModelProperty("是否初始化版本")
    private boolean isInitVersion = false;

    @ApiModelProperty("源制单人ID")
    private Long sourcePreparedBy;
}
