package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 营销客群-线索池筛选条件
 *
 * @author lwk
 * @since 2026-03-19
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailClueProfile", description = "营销客群-线索池筛选条件")
public class EdmUmailClueProfile implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("线索位置 1私海 2公海")
    private Integer clueLocation;

    @ApiModelProperty("线索阶段")
    private List<String> clueStage;

    @ApiModelProperty("线索等级")
    private List<String> clueLevel;

    @ApiModelProperty("线索来源")
    private List<String> clueSource;

    @ApiModelProperty("是否建档 1是 0否")
    private List<Integer> isProfiled;
}
