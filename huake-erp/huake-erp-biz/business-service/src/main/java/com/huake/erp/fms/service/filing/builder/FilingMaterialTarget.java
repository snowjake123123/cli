package com.huake.erp.fms.service.filing.builder;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.model.system.entity.SysFileRelated;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 退税备案资料重建目标:一类资料下若干"关联单据行"在"此刻"的期望状态。
 * 由 {@link FilingMaterialTargetBuilder} 按来源模块关联链实时查询所得,只描述、不落库;
 * 与库内既有资料的比对与对齐统一由 FmsTaxRefundFilingMaterialSyncService 编排。
 *
 * <p>背景:备案库持有来源附件的"引用副本"(fms_tax_refund_filing_material_file,file_source=2),
 * 文件本体由 sys_file 保存，备案库按来源附件关联记录保存引用快照。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
@Getter
@Setter
public class FilingMaterialTarget {

    /** 资料类型(FilingMaterialTypeEnum) */
    private Integer materialType;

    /** 关联单据类型（BizSourceBillTypeEnum）。 */
    private Integer relatedBillType;

    /** 关联单据ID(资料行唯一键的组成部分:materialType + relatedBillType + relatedBillId) */
    private Long relatedBillId;

    /** 关联单据编号快照(资料弹框行展示) */
    private String relatedBillNo;

    /** 来源当前附件集合(重建后该行下应存在的同步文件) */
    private List<TargetFile> files = new ArrayList<>();

    /**
     * 追加一份目标附件。
     */
    public void addFile(Long fileId, String fileName, Long uploadBy, Date uploadTime) {
        addFile(null, fileId, fileName, uploadBy, uploadTime);
    }

    public void addFile(SysFileRelated source) {
        addFile(source.getRelatedId(), source.getFileId(),
                StrUtil.blankToDefault(source.getObjFileName(), source.getFileName()),
                source.getCreateBy(), source.getCreateTime());
    }

    private void addFile(Long sourceRelatedId, Long fileId, String fileName, Long uploadBy, Date uploadTime) {
        TargetFile file = new TargetFile();
        file.setSourceRelatedId(sourceRelatedId);
        file.setFileId(fileId);
        file.setFileName(fileName);
        file.setUploadBy(uploadBy);
        file.setUploadTime(uploadTime);
        this.files.add(file);
    }

    /**
     * 重建目标文件:来源当前一份附件的引用快照。
     */
    @Getter
    @Setter
    public static class TargetFile {

        /** 来源附件关联 ID，直接保存 fileId 的来源为空。 */
        private Long sourceRelatedId;

        /** 附件ID(sys_file) */
        private Long fileId;

        /** 附件名称快照 */
        private String fileName;

        /** 来源附件上传人ID(可空,来源模块未记录时为 null) */
        private Long uploadBy;

        /** 来源附件上传时间(可空) */
        private Date uploadTime;
    }
}
