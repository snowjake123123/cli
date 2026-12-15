package com.huake.erp.wecom.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 企微客户关联档案联系人分页请求。
 *
 * <p>请求字段与沟通服务的档案联系人分页接口保持一致，其中chatContactId在企微场景下
 * 表示企微外部联系人镜像ID。</p>
 *
 * @author sunxk
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微客户关联档案联系人分页请求")
public class WecomArchiveActiveContactReqVo extends PageVO {

    @NotNull(message = "{NotNull.WecomArchiveActiveContactReqVo.chatContactId}")
    @ApiModelProperty(value = "企微外部联系人镜像ID", required = true)
    private Long chatContactId;

    @NotNull(message = "{NotNull.WecomArchiveActiveContactReqVo.billId}")
    @ApiModelProperty(value = "ERP档案ID", required = true)
    private Long billId;

    @NotNull(message = "{NotNull.WecomArchiveActiveContactReqVo.billType}")
    @ApiModelProperty(value = "档案类型：58客户、59供货商、60承运商、61服务商", required = true)
    private Integer billType;

    @ApiModelProperty(value = "模块名称", hidden = true)
    private String moduleName;

    @ApiModelProperty(value = "联系人排序ID集合", hidden = true)
    private List<Long> contactIdSort;
}
