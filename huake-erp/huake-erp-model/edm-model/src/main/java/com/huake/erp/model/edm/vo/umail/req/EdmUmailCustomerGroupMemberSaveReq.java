package com.huake.erp.model.edm.vo.umail.req;

import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupMember;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Setter
@Getter
@ApiModel(value = "EdmUmailCustomerGroupMemberSaveReq", description = "联系人保存信息")
public class EdmUmailCustomerGroupMemberSaveReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -956399399861476316L;

    @ApiModelProperty("是否全选 1是0否")
    private Boolean selectAll;

    @ApiModelProperty("非全选时数据id,客户/线索id")
    private List<EdmUmailCustomerGroupMember> datas;

    @ApiModelProperty("全选时排除线索id")
    private List<EdmUmailCustomerGroupMember> excludeDatas;

    @ApiModelProperty("数据来源：1客户 2线索 3新增 4导入")
    private Integer source;

    @ApiModelProperty("是否重新筛选 1是0否")
    private Boolean reFilter;
}
