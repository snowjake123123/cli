package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 展会维护弹窗保存入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会维护弹窗保存入参")
public class MarketingExhibitionMaintainSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9086995066760756973L;

    @ApiModelProperty("展会基础信息")
    private MarketingExhibitionSaveReqVo exhibition;

    @ApiModelProperty("待新增或修改的届次")
    private MarketingExhibitionMaintainSessionReqVo session;

    @ApiModelProperty("待删除届次ID集合")
    private List<Long> deleteSessionIds;

    @ApiModelProperty("当前选中的已有届次ID")
    private Long selectedSessionId;
}
