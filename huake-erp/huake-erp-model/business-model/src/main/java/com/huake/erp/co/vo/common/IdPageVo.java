package com.huake.erp.co.vo.common;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-09
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = false)
public class IdPageVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -6446107489957459289L;

    @NotNull(message = "{NotNull.IdPageVo.id}")
    private Long id;
    /**
     * CoConferenceRelatedDocTypeEnum
     */
    @ApiModelProperty("id的类型 1纪要 2决议 3复盘")
    private Integer idType;

    @ApiModelProperty("会议id")
    private Long conferenceId;

    private List<Long> ids;

}
