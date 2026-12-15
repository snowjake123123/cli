package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 企微客户关联ERP供货商、承运商或服务商档案概览。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
public class WecomAssociatedOtherArchiveRespVo {

    @ApiModelProperty("档案类型，对应业务单据类型")
    private Integer archiveType;

    @ApiModelProperty("主关联档案信息")
    private WecomPrimaryAssociatedOtherArchiveRespVo primaryAssociatedSupplierInfo;

    @ApiModelProperty("主关联档案联系人数量")
    private Integer primaryAssociatedContactCount = 0;

    @ApiModelProperty("普通关联档案信息")
    private List<WecomGeneralAssociatedArchiveRespVo> generalAssociatedArchiveInfos =
            new ArrayList<>();
}
