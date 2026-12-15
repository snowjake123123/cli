package com.huake.erp.file.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.model.base.constants.PrivateFilePaths;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFileRelated;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 通用文件接口对私有读文件的拦截：私有读文件（如 AI 云记录音）只能在所属业务里鉴权后用限时签名地址访问，
 * 通用的上传、下载、复制、取流、删对象、关联增删都不能碰它们，否则会绕开业务权限，或让业务仍在用的文件失去引用。
 *
 * <p>「私有」有两种认法，任一命中即拒绝：
 * <ul>
 *   <li>按路径（{@link PrivateFilePaths}）——按 id 操作时也核对最终路径，防止有人把公共记录指向私有对象；</li>
 *   <li>按登记：sys_file.private_read = 1。</li>
 * </ul>
 * 文件管理列表在 SQL 里直接排除私有读文件。</p>
 *
 * @author kian
 * @since 2026-11-25
 */
@Component
public class PrivateFileGuard {
    @Resource
    private SysFileMapper sysFileMapper;

    /**
     * 是否私有路径（规则见 {@link PrivateFilePaths}）。
     *
     * @param key OSS key
     * @return 是否
     */
    public static boolean isPrivatePath(String key) {
        return PrivateFilePaths.isPrivate(key);
    }

    /**
     * 拒绝私有读业务类型。
     *
     * @param objType 业务类型
     */
    public void rejectType(Integer objType) {
        if (FileObjTypeEnum.isPrivate(objType)) {
            throw forbidden();
        }
    }

    /**
     * 拒绝通用入口新增或修改私有读的关联：业务类型是私有读，或文件是私有读文件。
     *
     * @param relations 待写入的关联（新增的看 objType 和 fileId，修改的看 relatedId）
     */
    public void rejectRelations(Collection<SysFileRelated> relations) {
        if (CollUtil.isEmpty(relations)) {
            return;
        }
        relations.forEach(item -> rejectType(item.getObjType()));
        reject(relations.stream().map(SysFileRelated::getFileId).filter(Objects::nonNull).toList(),
                relations.stream().map(SysFileRelated::getRelatedId).filter(Objects::nonNull).toList(), null);
    }

    /**
     * 拒绝涉及私有读文件的文件 id。
     *
     * @param fileIds 文件 id
     */
    public void rejectFiles(Collection<Long> fileIds) {
        reject(fileIds, null, null);
    }

    /**
     * 拒绝涉及私有读文件的关联 id。
     *
     * @param relatedIds 关联 id
     */
    public void rejectRelated(Collection<Long> relatedIds) {
        reject(null, relatedIds, null);
    }

    /**
     * 拒绝私有路径或私有读文件的路径。
     *
     * @param paths 存储路径（OSS key）
     */
    public void rejectPaths(Collection<String> paths) {
        if (CollUtil.isNotEmpty(paths) && paths.stream().anyMatch(PrivateFileGuard::isPrivatePath)) {
            throw forbidden();
        }
        reject(null, null, paths);
    }

    private void reject(Collection<Long> fileIds, Collection<Long> relatedIds, Collection<String> paths) {
        if (CollUtil.isEmpty(fileIds) && CollUtil.isEmpty(relatedIds) && CollUtil.isEmpty(paths)) {
            return;
        }
        if (sysFileMapper.countPrivate(fileIds, relatedIds, paths == null ? null : List.copyOf(paths), PrivateFilePaths.likePatterns()) > 0) {
            throw forbidden();
        }
    }

    private static ServiceException forbidden() {
        return new ServiceException(FileErrorCode.PRIVATE_FILE_FORBIDDEN);
    }
}
