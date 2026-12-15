package com.huake.erp.bp.vo.resp;

import com.huake.erp.bp.entity.BpCategoryCorrelation;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 供货商分类扩展信息表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货商分类扩展信息表")
public class BpCategoryCorrelationRespVo extends BpCategoryCorrelation {

    @Serial
    private static final long serialVersionUID = 3207458620305169457L;
    /**
     * 供货商分类名称
     */
    @ApiModelProperty("供货商分类名称")
    private String categoryName;

}
