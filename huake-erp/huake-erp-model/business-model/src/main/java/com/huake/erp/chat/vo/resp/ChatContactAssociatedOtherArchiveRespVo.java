package com.huake.erp.chat.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-11-27
 */
@Getter
@Setter
@ApiModel("沟通联系人关联供应商、承运商、服务商档案")
public class ChatContactAssociatedOtherArchiveRespVo implements Serializable {

    @ApiModelProperty("档案类型")
    private Integer archiveType;

    @ApiModelProperty
    private PrimaryAssociatedOtherArchiveInfo primaryAssociatedSupplierInfo;

    @ApiModelProperty("主关联档案联系人数量")
    private Integer primaryAssociatedContactCount;

    @ApiModelProperty
    private List<GeneralAssociatedArchiveInfo> generalAssociatedArchiveInfos;

}
