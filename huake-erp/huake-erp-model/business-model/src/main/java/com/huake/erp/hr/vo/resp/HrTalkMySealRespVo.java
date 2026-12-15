package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 当前用户电子签章响应（实时取章，无签章 sealUrl 为空，签字时后端落快照，GGXM-2771 重构 B10）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkMySealRespVo", description = "当前用户电子签章响应")
public class HrTalkMySealRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前签章文件路径，无签章为空，签字确认时必须非空。
     */
    @ApiModelProperty("签章文件路径(无签章为空,不可签字确认)")
    private String sealUrl;
}
