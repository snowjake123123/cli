package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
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
 * 资产标准规格物品分页/详情/放大镜响应
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetStandardItemResp", description = "资产标准规格物品分页/详情/放大镜响应")
public class AssetStandardItemResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("标准规格物品id")
    private Long standardItemId;

    @ApiModelProperty("规格编号")
    private String billCode;

    @ApiModelProperty("标准品名")
    private String specName;

    @ApiModelProperty("规格型号")
    private String specModel;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("资产分类id集合")
    private List<Long> categoryIds = new ArrayList<>();

    @ApiModelProperty("资产分类名称，只显示末级分类（父子同挂时父级不展示），多分类以英文逗号分隔")
    private String categoryNames;

    @ApiModelProperty("状态 0启用 1停用")
    private Integer status;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新人id")
    private Long updateBy;

    @ApiModelProperty("更新人姓名")
    private String updateName;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
}
