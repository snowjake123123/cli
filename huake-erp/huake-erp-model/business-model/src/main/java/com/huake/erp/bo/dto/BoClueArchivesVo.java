package com.huake.erp.bo.dto;

import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 线索归档vo
 *
 * @author lwk
 * @date 2025/03/11
 */
@EqualsAndHashCode(callSuper = true)
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "BoClueArchivesVo", description = "线索归档vo")
public class BoClueArchivesVo extends SysContactVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1324587654321L;

    @ApiModelProperty(value = "线索id")
    private Long clueId;
}
