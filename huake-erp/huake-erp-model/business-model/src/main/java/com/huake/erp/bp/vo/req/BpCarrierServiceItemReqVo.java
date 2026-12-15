package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 承运商服务项目查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("承运商服务项目查询参数实体类")
public class BpCarrierServiceItemReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -8683377104112406154L;

    /**
     * 承运商id
     */
    @ApiModelProperty("承运商id")
    private Long carrierId;
}
