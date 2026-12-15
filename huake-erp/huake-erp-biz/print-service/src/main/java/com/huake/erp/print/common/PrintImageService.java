package com.huake.erp.print.common;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.file.service.SysFileService;
import javax.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 打印数据里的图片：文件路径或文件 ID 换成浏览器、ql-print 都能取到的地址（与前端显示图片同一口径）
 *
 * @author kian
 * @since 2026-11-02
 */
@Service
public class PrintImageService {

    /** 仅放行安全光栅图片 data URI（拦截 data:image/svg+xml、data:text/html 等可携带脚本的负载） */
    private static final Pattern SAFE_DATA_IMAGE_PREFIX = Pattern.compile(
            "^data:image/(?:png|jpeg|jpg|webp|gif)(?:;[a-z0-9._-]+=[a-z0-9._-]+)*(?:;base64)?,",
            Pattern.CASE_INSENSITIVE);

    @Resource
    private SysFileService sysFileService;

    /**
     * 文件存储路径 → 访问地址
     *
     * @param path 文件存储路径；已经是 http(s) 完整地址或安全光栅图片 data URI 时原样返回，不安全 data URI 返回 null
     * @return 访问地址，路径为空或不合法时返回 null
     */
    public String url(String path) {
        if (CharSequenceUtil.isBlank(path)) {
            return null;
        }
        String trimmed = path.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed;
        }
        if (lower.startsWith("data:")) {
            Matcher matcher = SAFE_DATA_IMAGE_PREFIX.matcher(trimmed);
            return matcher.lookingAt() && matcher.end() < trimmed.length() ? trimmed : null;
        }
        return sysFileService.getFileAccessUrl(trimmed);
    }

    /**
     * 一批文件 ID → 访问地址（一次查询；sys_file.file_path 是完整地址时直接用，与前端显示同一口径）
     *
     * @param fileIds 文件 ID
     * @return 文件 ID → 访问地址，不存在的不出现
     */
    public Map<Long, String> fileUrls(Collection<Long> fileIds) {
        List<Long> ids = fileIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        Map<Long, String> urls = new HashMap<>();
        if (!ids.isEmpty()) {
            sysFileService.listByIds(ids).forEach(f -> {
                String accessUrl = url(f.getFilePath());
                if (accessUrl != null) {
                    urls.put(f.getFileId(), accessUrl);
                }
            });
        }
        return urls;
    }

    /**
     * 文件 ID → 访问地址
     *
     * @param fileId 文件 ID
     * @return 访问地址，文件不存在时返回 null
     */
    public String fileUrl(Long fileId) {
        if (!JHLongUtil.isNotNullOrZero(fileId)) {
            return null;
        }
        SysFile file = sysFileService.getById(fileId);
        return Objects.isNull(file) ? null : url(file.getFilePath());
    }
}
