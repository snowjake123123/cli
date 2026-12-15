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
 * 企微客户可关联ERP业务伙伴档案动态漏斗请求。
 *
 * <p>JSON字段与BpArchivesChatPageReqVo保持一致，chatContactId在企微场景表示
 * 企微外部联系人镜像ID。</p>
 *
 * @author sunxk
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("企微业务伙伴档案动态漏斗请求")
public class WecomBpArchiveFunnelReqVo extends PageVO {

    @NotNull(message = "{NotNull.WecomBpArchiveFunnelReqVo.chatContactId}")
    @ApiModelProperty(value = "企微外部联系人镜像ID", required = true)
    private Long chatContactId;

    @ApiModelProperty("分类ID集合")
    private List<Long> categoryIds;

    @ApiModelProperty("分管人ID集合")
    private List<Long> changeUserIds;

    @ApiModelProperty("是否查询无分管人档案")
    private Boolean changeUserIsNull;

    @ApiModelProperty("启用禁用：0启用、1禁用、2回收站")
    private Integer status;

    @ApiModelProperty(value = "当前用户ID", hidden = true)
    private Long userId;

    @ApiModelProperty("供货商类型：0采购单位、1生产单位、2委外单位")
    private Integer supplierType;
}
