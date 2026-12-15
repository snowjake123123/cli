package com.huake.erp.product.vo.req;


import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.util.List;

/**
 * 查询附件信息表列表--多数据
 *
 * @author kimi
 * @since 2024-04-01
 **/
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "FileOrderReqVo", description = "查询附件信息表列表--多数据")
public class FileOrderReqVo extends KeywordVo {

    @Serial
    private static final long serialVersionUID = -8330833152199192964L;

    @ApiModelProperty("objIds")
    @NotEmpty(message = "{NotEmpty.FileOrderReqVo.objIds}")
    private List<Long> objIds;

    private Integer objType;

    private Integer bizType;
}
