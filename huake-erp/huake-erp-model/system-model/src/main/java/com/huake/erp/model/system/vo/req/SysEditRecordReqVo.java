package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 修改记录分页筛选入参
 *
 * @author kimi
 * @since 2023-06-19
 **/
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysEditRecordReqVo", description = "修改记录分页筛选入参")
public class SysEditRecordReqVo extends PageVO {
    @ApiModelProperty("被修改的数据id")
    private Long dataId;

    @ApiModelProperty("模块区分 ")
    private Integer tableNo;

    @ApiModelProperty("字段名称(用于字段名称模糊搜索)")
    private List<String> fieldNameList;
}
