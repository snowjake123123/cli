package com.huake.erp.crm.vo.resp.app;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 冲突查询分页数据返回
 *
 * @author heyangyang
 * @since 2024-02-01
 */

@Setter
@Getter
@ToString
@ApiModel(value = "CrmConflictPageAppRespVo", description = "移动端客户冲突查询分页数据返回")
public class CrmConflictPageAppRespVo extends CrmCustomerBaseAppRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2833694057714679431L;

    /**
     * 释放日期
     */
    @ApiModelProperty("释放日期")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date releaseDate;

    /**
     * 释放原因
     */
    @ApiModelProperty("释放原因")
    private String reason;

    /**
     * 客户状态
     */
    @ApiModelProperty("客户状态：0:常规状态1:公海池2:客户池3:黑名单")
    private Integer customerStatus;

    /**
     * 分管人用户集合
     */
    @ApiModelProperty("分管人用户集合")
    private List<CrmChargeUserVo> chargeUsers = new ArrayList<>();

    /**
     * 所属位置
     */
    @ApiModelProperty("所属位置")
    private String position;
}