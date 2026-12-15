package com.huake.erp.wms.vo.req;

import com.google.common.collect.Sets;
import com.huake.erp.model.base.vo.DownListVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;

/**
 * @author xiaokang
 * @since 2023-05-30
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode
public class WmsExpressTransOptionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3256414843443852692L;

    @ApiModelProperty("制单人")
    private Set<DownListVo> creator = Sets.newHashSet();

    @ApiModelProperty("所属部门")
    private Set<DownListVo> dept = Sets.newHashSet();

    @ApiModelProperty("承运商")
    private Set<DownListVo> carrier = Sets.newHashSet();

}

