package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 国家时区vo
 *
 * @author xiaokang
 * @since 2024-03-31
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
@ApiModel("id与对应参数value 格式的返回参数")
public class SysCountryTimeZoneVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1230696515934975226L;

    @ApiModelProperty("国家id")
    private Long id;

    @ApiModelProperty("对应国家英文简称")
    private String code;

    @ApiModelProperty("对应国家英文名称")
    private String enName;

    @ApiModelProperty("对应国家中文名称")
    private String cnName;

    @ApiModelProperty("对应国家时区")
    private String timeZone;

}
