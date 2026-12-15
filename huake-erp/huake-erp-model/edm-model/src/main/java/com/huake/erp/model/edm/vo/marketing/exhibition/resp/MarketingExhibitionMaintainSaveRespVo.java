package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会维护弹窗保存返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会维护弹窗保存返参")
public class MarketingExhibitionMaintainSaveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1211822703948476264L;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("展会版本")
    private Integer exhibitionVersion;

    @ApiModelProperty("已保存届次ID集合")
    private List<Long> savedSessionIds;

    @ApiModelProperty("已删除届次ID集合")
    private List<Long> deletedSessionIds;

    @ApiModelProperty("当前选中届次ID")
    private Long selectedSessionId;
}
