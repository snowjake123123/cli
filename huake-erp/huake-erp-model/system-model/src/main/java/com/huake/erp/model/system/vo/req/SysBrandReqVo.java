package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 品牌信息表(SysBrand)请求视图类
 *
 * @author kimi
 * @since 2022-11-18
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysBrandReqVo", description = "SysBrandReqVo对象")
public class SysBrandReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1238868272758211564L;

    /**
     * 品牌信息状态
     */
    @ApiModelProperty("品牌信息状态")
    private Integer isEnabled;
}

