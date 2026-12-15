package com.huake.erp.crm.vo.req.app;

import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 新增/编辑客户联系记录
 *
 * @author heyangyang
 * @since 2023-04-10
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmContactRecordUpsertVo", description = "CrmContactRecordUpsertVo对象")
public class CrmContactRecordUpsertAppVo extends CrmContactRecord implements Serializable {


    @ApiModelProperty("当前客户ID")
    private Long currentCustomerId;

    /**
     * 要删除的附件id
     */
    @ApiModelProperty("要删除的附件id")
    private List<Long> deleteFileIds;

    /**
     * 要增加的fileId集合
     */
    @ApiModelProperty("要增加的fileId集合")
    private List<Long> fileIds;

    /**
     * 要更新的联系人信息
     */
    @ApiModelProperty("要更新的联系人信息")
    private ContactTypeFiledValue contactTypeFiledValue;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;

}
