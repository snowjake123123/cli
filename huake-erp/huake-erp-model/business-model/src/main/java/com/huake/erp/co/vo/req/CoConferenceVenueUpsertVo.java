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
 * 会议地点新增修改实体类
 *
 * @author jiangzc
 * @since 2025-02-22
 */
@Getter
@Setter
@ToString
@ApiModel("会议地点新增修改实体类")
public class CoConferenceVenueUpsertVo extends CoConferenceTypeUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6806998559364810234L;

    @NotNull(message = "{NotNull.CoConferenceVenueUpsertVo.seatingCapacity}")
    @ApiModelProperty("可容纳人数")
    private Integer seatingCapacity;

    @ApiModelProperty("会议设备")
    private String equipment;


}
