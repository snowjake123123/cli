package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.BizExportMark;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 唛头信息编辑
 *
 * @author heyangyang
 * @since 2023-05-24
 */
@Getter
@Setter
@ApiModel("出口订单唛头信息修改")
public class BizMarkEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8109099149894734902L;

    /**
     * 主键id
     */
    @NotNull(message = "{NotNull.BizMarkEditVo.id}")
    private Long id;

    /**
     * 出口订单-物流信息
     */
    @ApiModelProperty("出口订单-物流信息")
    @Valid
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "{NotNull.BizMarkEditVo.mark}")
    private BizExportMark mark;

    /**
     * 唛头信息
     */
    @ApiModelProperty("唛头信息")
    private BizFileReq fileReq;

}
