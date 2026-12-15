package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 联系记录详细信息返回
 *
 * @author heyangyang
 * @since 2023-04-11
 */
@Getter
@Setter
@ApiModel(value = "CrmContactRecordDetailVo", description = "CrmContactRecordDetailVo对象")
public class CrmContactRecordDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3757520886476729444L;

    /**
     * 联系记录信息
     */
    @ApiModelProperty("联系记录信息")
    private CrmContactRecordRespVo contactRecord;

    /**
     * 联系记录附件
     */
    @ApiModelProperty("联系记录附件")
    private List<BizFileResp> files;

}
