package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * UMail客群新建时动态查询客户分页参数
 *
 * @author lwk
 * @since 2026-03-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel("UMail客群客户详情分页查询参数")
public class EdmUmailCustomerGroupMemberPageReq extends PageVO {

    @ApiModelProperty("搜索关键词(名称、编号等)")
    private String keyword;

    @ApiModelProperty(value = "客群id", required = true)
    private Long groupId;

    @ApiModelProperty(value = "数据来源：1客户 2线索 3新增 4导入", required = true)
    private Integer source;
}
