package com.huake.erp.co.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;

/**
 * 会议类型新增修改实体类
 *
 * @author jiangzc
 * @since 2025-02-21
 */
@Getter
@Setter
@ToString
@ApiModel("会议类型新增修改实体类")
public class CoConferenceTypeUpsertVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8487691611309946192L;

    @NotBlank(message = "{NotBlank.CoConferenceTypeUpsertVo.infoName}")
    @ApiModelProperty("信息名称")
    private String infoName;

}
