package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 客户联系记录统计
 *
 * @author xiaokang
 * @since 2023-12-08
 */
@Getter
@Setter
@ApiModel(value = "CrmContactRecordStatisticVo", description = "CrmContactRecordStatisticVo对象")
public class CrmContactRecordStatisticVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3757520886476729444L;

    /**
     * 用户数据
     */
    @ApiModelProperty("用户数据")
    private List<CrmContactRecordUserVo> userRecords;

    /**
     * 成交数据
     */
    @ApiModelProperty("成交数据")
    private CrmContactRecordTotalVo dealRecord;

    /**
     * 总数据
     */
    @ApiModelProperty("总数据")
    private CrmContactRecordTotalVo totalRecord;
}
