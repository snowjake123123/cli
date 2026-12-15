package com.huake.erp.co.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 会议类型反参
 *
 * @author jiangzc
 * @since 2025-02-21
 */
@Getter
@Setter
@ToString
@ApiModel("会议类型反参")
public class CoConferenceVenueVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6283303906300718711L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("地点名称")
    private String infoName;

    @ApiModelProperty("可容纳人数")
    private Integer seatingCapacity;

    @ApiModelProperty("会议设备")
    private String equipment;

    @ApiModelProperty("是否启用")
    private Boolean enable;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
