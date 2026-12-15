package com.huake.erp.user.vo.req;

import com.huake.erp.user.entity.SysOrgAddressee;
import com.huake.erp.user.entity.SysOrganization;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 组织初始化vo
 *
 * @author kimi
 * @since 2023-03-07
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "SysOrganizationUpsertVo", description = "组织初始化vo")
public class SysOrganizationUpsertVo {

    @ApiModelProperty("组织信息")
    @NotNull(message = "{NotNull.SysOrganizationUpsertVo.sysOrganization}")
    private SysOrganization sysOrganization;

    @ApiModelProperty("组织收件信息")
    private List<SysOrgAddressee> addressees;

    @ApiModelProperty("公司管理修改记录")
    private OrgEditDataVo editDataVo;

    @ApiModelProperty("文件信息")
    private List<BizFileReqVo> fileReq;
}
