package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 附件分页查询类
 *
 * @author heyangyang
 * @since 2024-04-24
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmAttachmentPageReqVo", description = "客户往来附件查询条件")
public class CrmAttachmentPageReqVo extends PageVO {

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("来源 0 上传附件 1 联系记录 2 邮件同步")
    private Integer source;

    @ApiModelProperty(value = "联系人邮件集合有数据查询 有数据查询邮件 没有数据不查询客户", hidden = true)
    private List<String> emails;
    
    @ApiModelProperty(value = "客户姓名(发送来的邮件创建人默认是客户名称)", hidden = true)
    private String customerName;
}
