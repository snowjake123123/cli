package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Collection;
import java.util.List;

/**
 * 计量单位筛选条件
 *
 * @author kimi
 * @since 2022-11-24
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "SysMeteringUnitReqVo", description = "SysMeteringUnitReqVo对象")
public class SysMeteringUnitReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -5098799649408192196L;

    @ApiModelProperty("计量单位状态")
    private Integer unitStatus;

    @ApiModelProperty(value = "计量单位类别值,字典取值0长度1重量2时间3面积4货币5体积6容量7包装8其他")
    private List<Integer> unitTypeValues;

    @ApiModelProperty(value = "计量单位类别")
    private List<String> unitTypeNames;

    @ApiModelProperty(hidden = true, value = "计量单位名称集合")
    private Collection<String> unitNames;
    /**
     * 是否系统内置
     */
    @ApiModelProperty("是否系统内置")
    private Boolean isBuildIn;
    private Long tenantId;


    public SysMeteringUnitReqVo(Long tenantId) {
        this.tenantId = tenantId;
    }
}

