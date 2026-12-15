package com.huake.erp.model.base.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author kimi
 * @since 2022-12-07
 */
@Setter
@Getter
@ToString
public class BaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8406304868815077832L;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
}
