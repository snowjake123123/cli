package com.huake.erp.model.system.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 文件vo
 *
 * @author xiaokang
 * @since 2024-10-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysFileVo", description = "附件VO")
public class SysFileVo extends SysFile {

    @Serial
    private static final long serialVersionUID = 6560492516311664112L;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人")
    private String createName;

}
