package com.huake.erp.co.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 关联、取消关联请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-07
 */
@Getter
@Setter
@ToString
@ApiModel("关联、取消关联请求参数实体类")
public class CoConferenceRelevanceReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -5145510048632970268L;

    @NotNull(message = "{NotNull.CoConferenceRelevanceReqVo.id}")
    @ApiModelProperty("关联主体id")
    private Long id;

    /**
     * CoConferenceRelatedDocTypeEnum
     */
    @ApiModelProperty("关联项类型,0：会议，1：纪要，2：决议，3：复盘")
    private Integer idType;

    @NotNull(message = "{NotNull.CoConferenceRelevanceReqVo.relevanceId}")
    @ApiModelProperty("关联项id")
    private Long relevanceId;

    @NotNull(message = "{NotNull.CoConferenceRelevanceReqVo.type}")
    @ApiModelProperty("关联项类型,0:会议，1：纪要、2：决议、3：复盘，4：任务，5：计划，6：目标，7，附件")
    private Integer type;

}
