package com.huake.erp.co.vo.resp;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.huake.erp.co.entity.CoDocument;
import com.huake.erp.co.entity.CoDocumentCategory;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 文档分页列表返回数据
 *
 * @author heyangyang
 * @since 2023-06-30
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoDocumentPageRespVo", description = "文档分页返回数据")
public class CoDocumentPageRespVo extends CoDocument {

    @Serial
    private static final long serialVersionUID = -3543944473367110856L;

    /**
     * 分类数据集合
     */
    @ApiModelProperty(name = "分类数据集合")
    private List<CoDocumentCategory> categories;

    /**
     * 文件名称
     */
    @ApiModelProperty("文件名称")
    @JsonProperty("fileRealName")
    private String fileName;

    /**
     * 业务外部名称
     */
    @ApiModelProperty("业务外部名称")
    private String objFileName;


    /**
     * 文件大小
     */
    @ApiModelProperty("文件大小")
    private String fileSize;
    private Long fileId;

    /**
     * 文件路径
     */
    @ApiModelProperty("文件路径")
    private String filePath;

    /**
     * 文件大小
     */
    @ApiModelProperty("创建人名称")
    private String createName;

    /**
     * 文件后缀
     */
    @ApiModelProperty("文件后缀")
    private String fileExt;

    /**
     * 文件详情信息
     */
    @ApiModelProperty("文件详情信息")
    @TableField(exist = false)
    private List<BizFileResp> fileResp;

    @Override
    public String getName() {
        if (StrUtil.isNotBlank(objFileName)) {
            return objFileName;
        } else {
            return super.getName();
        }
    }
}
