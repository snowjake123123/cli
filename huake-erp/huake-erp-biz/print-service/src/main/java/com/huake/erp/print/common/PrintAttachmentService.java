package com.huake.erp.print.common;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.model.base.constants.FileConstants;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.print.doc.PrintAttachment;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * 单据的附件 → 打印数据里的附件：PDF 和图片可以打印（与旧版打印同一口径）；其他格式也列出来但标为 other、不给地址，
 * 预览页提示「不能打印」；损坏的文件跳过，同一文件只出现一次
 *
 * @author kian
 * @since 2026-11-03
 */
@Service
public class PrintAttachmentService {

    private static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png");
    private static final String PDF = "pdf";
    private static final String OTHER = "other";

    @Resource
    private PrintImageService imageService;

    /**
     * 附件分组。名称显示在预览页的「打印附件」里（预览页是中文界面，不随打印语言变）
     */
    public enum Group {

        /** 单据附件 */
        DOC("doc", "单据附件"),
        /** 产品关联附件 */
        PRODUCT("product", "产品关联附件");

        private final String code;
        private final String name;

        Group(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }

    /**
     * 一组文件 → 可打印的附件
     *
     * @param files 单据附件或产品关联附件
     * @param group 分组
     * @return 可打印的附件
     */
    public List<PrintAttachment> of(List<BizFileResp> files, Group group) {
        if (CollUtil.isEmpty(files)) {
            return List.of();
        }
        Set<Long> seen = new HashSet<>();
        return files.stream()
                .filter(f -> f.getFileId() != null && seen.add(f.getFileId()))
                .filter(f -> !Objects.equals(FileConstants.FILE_CORRUPTED, f.getFileSize()))
                .map(f -> {
                    String ext = extOf(f);
                    String type = typeOf(ext);
                    String url = OTHER.equals(type) ? null : imageService.url(f.getFilePath());
                    // 能打印的格式但取不到地址的跳过
                    return !OTHER.equals(type) && url == null ? null : new PrintAttachment(String.valueOf(f.getFileId()), f.getFileRealName(),
                            group.code, group.name, type, ext, url);
                })
                .filter(Objects::nonNull)
                .toList();
    }

    /** 小写扩展名，没有时为空串 */
    private static String extOf(BizFileResp f) {
        String ext = CharSequenceUtil.isNotBlank(f.getFileExt()) ? f.getFileExt() : FileUtil.extName(f.getFileStoragePath());
        return CharSequenceUtil.nullToEmpty(ext).toLowerCase(Locale.ROOT);
    }

    /** pdf / image；其他格式不能打印，为 other */
    private static String typeOf(String ext) {
        if (PDF.equals(ext)) {
            return PDF;
        }
        return ext != null && IMAGE_EXTS.contains(ext) ? "image" : OTHER;
    }
}
