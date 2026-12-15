package com.huake.erp.crm.vo.resp;

import com.huake.erp.common.MailTipConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件提示档案返回
 *
 * @author heyangyang
 * @since 2023-10-20
 */
@Getter
@Setter
@NoArgsConstructor
@ApiModel(value = "BusinessArchiveRespVo", description = "BusinessArchiveRespVo邮件提示档案对象")
public class BusinessArchiveRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8609373877576713927L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 档案名称
     */
    @ApiModelProperty("档案名称")
    private String name;

    /**
     * 类型 0 供货商 1 承运商 2 服务商 3 客户
     */
    @ApiModelProperty("类型")
    private Integer type;

    /**
     * 客户职位
     */
    @ApiModelProperty("客户位置")
    private String customerPosition;

    /**
     * 提示信息
     */
    @ApiModelProperty("提示信息")
    private String tipMessage;

    /**
     * 排序组 1客户-私域、2客户-公海、3客户-静默、4客户-黑名单、5客户-回收站、6供应商、7供应商-回收站 8承运商、9承运商-回收站 10服务商、11服务商-回收站
     */
    @ApiModelProperty("排序组")
    private int sortGroup = MailTipConstants.MAX_SORT;

    public BusinessArchiveRespVo(Long id, Integer type) {
        this.id = id;
        this.type = type;
    }

    public BusinessArchiveRespVo(Long id, Integer type, String tipMessage) {
        this.id = id;
        this.type = type;
        this.tipMessage = tipMessage;
    }

    public BusinessArchiveRespVo(Long id, String name, Integer type, String customerPosition, String tipMessage) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.customerPosition = customerPosition;
        this.tipMessage = tipMessage;
    }

    public BusinessArchiveRespVo(Long id, String name, Integer type, String tipMessage, String customerPosition, int sortGroup) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.tipMessage = tipMessage;
        this.customerPosition = customerPosition;
        this.sortGroup = sortGroup;
    }

    public BusinessArchiveRespVo(String tipMessage) {
        this.tipMessage = tipMessage;
    }
}
