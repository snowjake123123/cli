package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 产品分类查询请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-26
 */
@Getter
@Setter
@ToString
@ApiModel("产品分类查询请求参数实体类")
public class PdCategoryReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -311506201640027235L;

    @ApiModelProperty("创建人id集合")
    private List<Long> userIds;

    @ApiModelProperty("分类id")
    private Long categoryId;

}
