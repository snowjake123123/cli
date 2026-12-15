package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 权限校验调整
 *
 * @author heyangyang
 * @since 2025-06-10
 */

@Getter
@Setter
public class OperationPermissionCheckReqVo extends KeywordVo implements Serializable {

    @ApiModelProperty("表名称")
    private String tableName;

    @ApiModelProperty("列名称")
    private String primaryKeyName;

    @ApiModelProperty("主键集合")
    private List<Long> orderIdlist;

    @ApiModelProperty("级联列查询")
    private List<String> cascadePeopleFieldList;

    @ApiModelProperty("当前列查询")
    private List<String> currentPeopleFieldList;

}
