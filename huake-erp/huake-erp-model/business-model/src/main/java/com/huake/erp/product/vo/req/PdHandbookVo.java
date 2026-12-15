package com.huake.erp.product.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 产品手册基础信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-23
 */
@Getter
@Setter
@ToString
@ApiModel("产品手册基础信息实体类")
public class PdHandbookVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 9146514898347613526L;

    @ApiModelProperty("文件编号")
    private String fileCode;

    @ApiModelProperty("文件名称")
    private String fileName;

    @ApiModelProperty("文件关联id")
    private Long relatedId;

    @ApiModelProperty("文件类型id，调取辅助资料的文件类型")
    private Long fileTypeId;

    @ApiModelProperty("文件类型名称")
    private String fileTypeName;

    @ApiModelProperty(value = "业务类型枚举 7-产品SPU关联附件 8-产品SKU关联附件")
//    @NotNull(message = "业务类型不能为空")
    private Integer bizType;

    @ApiModelProperty("语言版本 0：中文，1：英文")
    private Integer languageVersion;

    @ApiModelProperty("分类id集合")
    @NotEmpty(message = "{NotEmpty.PdHandbookVo.categoryIds}")
    private List<Long> categoryIds;

    @NotNull(message = "{NotNull.PdHandbookVo.fileReq}")
    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

    @ApiModelProperty("授权用户的id集合")
    private List<Long> userIds;

    @ApiModelProperty("授权部门的id集合")
    private List<Long> deptIds;

}
