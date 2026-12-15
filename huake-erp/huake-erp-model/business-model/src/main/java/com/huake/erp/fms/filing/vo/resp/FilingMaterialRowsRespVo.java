package com.huake.erp.fms.filing.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 退税备案库资料上传弹框数据响应（一行一个关联单据，前端按资料类型合并单元格，R-19）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
@ApiModel(value = "FilingMaterialRowsRespVo", description = "退税备案库资料上传弹框数据响应")
public class FilingMaterialRowsRespVo {

    @ApiModelProperty("资料行列表")
    private List<Row> rows;

    /**
     * 资料行。
     */
    @Getter
    @Setter
    public static class Row {

        @ApiModelProperty("资料行 ID")
        private Long materialId;

        @ApiModelProperty("资料类型：1销售合同、2采购合同、3进项发票、4报关单证、5收汇凭证、6提运单、7运单、8退税申报表")
        private Integer materialType;

        @ApiModelProperty("关联单据类型（BizSourceBillTypeEnum），未关联时为空")
        private Integer relatedBillType;

        @ApiModelProperty("关联单据编号")
        private String relatedBillNo;

        @ApiModelProperty("资料行类型：0关联单据行、1未关联单据行")
        private Integer manualFlag;

        @ApiModelProperty("该行已上传文件列表")
        private List<FileItem> files;

        @ApiModelProperty("该行最近一次上传时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
        private Date lastUploadTime;

        @ApiModelProperty("该行最近上传人姓名")
        private String lastUploadByName;
    }

    /**
     * 资料文件项。
     */
    @Getter
    @Setter
    public static class FileItem {

        @ApiModelProperty("备案资料文件引用 ID，删除时使用")
        private Long materialFileId;

        @ApiModelProperty("附件 ID")
        private Long fileId;

        @ApiModelProperty("附件名称")
        private String fileName;

        @ApiModelProperty("附件预览地址，文件不可用时为空")
        private String filePath;

        @ApiModelProperty("上传时间")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
        private Date uploadTime;

        @ApiModelProperty("上传人姓名")
        private String uploadByName;
    }
}
