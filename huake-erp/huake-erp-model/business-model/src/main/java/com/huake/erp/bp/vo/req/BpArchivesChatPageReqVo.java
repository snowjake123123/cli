package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 查询参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-01
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("沟通-关联档案分页查询参数实体类")
public class BpArchivesChatPageReqVo extends PageVO {

    @ApiModelProperty("沟通联系人id")
    private Long chatContactId;

    @ApiModelProperty("分类id集合")
    private List<Long> categoryIds;

    @ApiModelProperty("分管人漏斗")
    private List<Long> changeUserIds;

    @ApiModelProperty("分管人为null")
    private Boolean changeUserIsNull;

    @ApiModelProperty("启用禁用 0启用 1禁用 2回收站")
    private Integer status;

    @ApiModelProperty("可查看数据的用户id")
    private Long userId;

    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

}
