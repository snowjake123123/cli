package com.huake.erp.file.service;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ContentTypeUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Collection;

/**
 * 服务端生成或转存的正式文件（转码、合并、抽轨结果等）按《文件存储标准》入库：
 * <ol>
 *   <li>{@link #store}：在业务事务之外调用。服务端算 MD5，按 MD5 串行地复用同访问级别的已有文件；没有就先登记 sys_file 再上传对象。
 *   先登记后上传、上传失败也不撤回：进程中途退出或上传结果不明时，留下的是「没有关联的文件记录」，由孤儿清理任务回收，
 *   不会出现库里查不到的对象，也不会撤掉别人可能已复用的记录；</li>
 *   <li>{@link #relate}：在业务主记录的同一事务里锁住文件记录、确认仍有效后写 sys_file_related，计入租户空间。
 *   与最后一次释放（{@link SysFileService#batchDeleteFilesByObjIdsAndType}）按文件记录串行，不会关联到正在被删的文件。</li>
 * </ol>
 * 业务事务失败时不用补偿：登记了没关联的文件由孤儿清理任务回收（与页面上传后没有提交表单相同）。
 *
 * <p>访问级别由业务类型决定（{@link FileObjTypeEnum#isPrivate}）。私有读文件的对象 key 带文件 id，每条记录独占自己的对象，
 * 删除一条记录的对象不会影响另一条。只支持 OSS：私有读依赖 OSS 对象 ACL 和签名地址。</p>
 *
 * @author kian
 * @since 2026-11-25
 */
@Slf4j
@Service
public class ServerFileService {
    private static final String STORE_LOCK = "file:server-store:";
    @Resource
    private SysFileMapper sysFileMapper;
    @Resource
    private RedissonClient redissonClient;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService fileRelatedService;

    /**
     * 当前租户存储空间已满时拒绝。上传入口（含浏览器直传发凭证）调用。
     */
    public void requireCapacity() {
        if (sysFileService.checkTenantCapacity(SecurityUtil.getUser().getTenantId())) {
            throw new ServiceException(CommonErrorCode.TENANT_FILE_CAPACITY_OVER_LIMIT);
        }
    }

    /**
     * 存成正式文件（须在事务外调用，登记即提交）。当前登录身份决定租户和组织目录；租户空间已满时拒绝。
     *
     * @param local    本地文件
     * @param fileName 文件名（展示用；扩展名即存储格式）
     * @param objType  业务类型（FileObjTypeEnum），同时决定访问级别
     * @return 已登记的文件（fileBytes 为真实字节数）
     * @throws IOException 读本地文件失败
     */
    public SysFile store(Path local, String fileName, Integer objType) throws IOException {
        if (!FileConstant.FILE_OSS.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            throw new ServiceException(FileErrorCode.FILE_TYPE_UNKNOWN);
        }
        requireCapacity();
        boolean privateRead = FileObjTypeEnum.isPrivate(objType);
        String md5;
        try (InputStream in = Files.newInputStream(local)) {
            md5 = DigestUtil.md5Hex(in);
        }
        long bytes = Files.size(local);
        // 同内容同访问级别的入库按 MD5 串行：后来的直接复用先到的，不重复上传、不重复占空间
        // 不设租约：看门狗续期到上传结束，大文件传得再久也不会中途放锁
        RLock lock = redissonClient.getLock(STORE_LOCK + (privateRead ? 1 : 0) + ":" + md5);
        lock.lock();
        try {
            SysFile file = reusable(md5, privateRead);
            if (file == null) {
                // 上传失败也不撤回登记：上传可能其实已写成（响应超时）。对象不存在的记录不会被复用，没有关联，由孤儿清理回收
                file = register(md5, fileName, bytes, objType, privateRead);
                upload(local, file.getFileStoragePath(), privateRead);
            }
            file.setFileRealName(fileName);
            file.setFileBytes(bytes);
            return file;
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 关联到业务对象，须在业务主记录的事务里调用。
     *
     * @param file    {@link #store} 的结果
     * @param objType 业务类型
     * @param objId   业务对象
     */
    @Transactional(rollbackFor = Exception.class)
    public void relate(SysFile file, Integer objType, Long objId) {
        relate(file, objType, objId, null, null);
    }

    /**
     * 关联到业务对象并标明文件用途，须在业务主记录的事务里调用。例如产品图片要区分主图和细节图。
     *
     * @param file    {@link #store} 的结果
     * @param objType 业务类型
     * @param objId   业务对象
     * @param bizType 文件用途（FileBizTypeEnum），可空
     * @param isMain  是否主图（FileMainImgEnum），可空
     */
    @Transactional(rollbackFor = Exception.class)
    public void relate(SysFile file, Integer objType, Long objId, Integer bizType, Integer isMain) {
        if (sysFileMapper.lockLiveFiles(List.of(file.getFileId())).isEmpty()) {
            // store 之后文件被孤儿清理或最后一次释放删掉了：让调用方重新存
            throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        SysFileRelated related = new SysFileRelated();
        related.setFileId(file.getFileId());
        related.setFileName(file.getFileRealName());
        related.setObjFileName(file.getFileRealName());
        related.setFileBytes(file.getFileBytes());
        related.setObjType(objType);
        related.setObjId(objId);
        related.setBizType(bizType);
        related.setIsMain(isMain);
        related.setTenantId(user.getTenantId());
        related.setOrgId(user.getOrgId());
        related.setCreateBy(user.getUserId());
        related.setCreateTime(new Date());
        fileRelatedService.save(related);
    }

    /**
     * 在业务事务里锁住一批 {@link #store} 存好的文件，返回仍有效的。store 与 relate 之间若被孤儿清理标记删除，
     * relate 会抛异常并让整个业务事务回滚；批量写入的调用方先用它挑出有效的文件，跳过失效的，不至于整批失败。
     *
     * @param fileIds 文件 id
     * @return 仍有效的文件 id（已加行锁，直到事务结束）
     */
    @Transactional(rollbackFor = Exception.class)
    public Set<Long> lockLive(Collection<Long> fileIds) {
        return fileIds.isEmpty() ? Set.of() : new HashSet<>(sysFileMapper.lockLiveFiles(fileIds));
    }

    private SysFile reusable(String md5, boolean privateRead) {
        // 私有读的还要核对对象实际是私有 ACL：ACL 不对的（如迁移时发现、等待回收的）不能再拿来用
        return sysFileMapper.getByMd5Code(List.of(md5), privateRead ? 1 : 0).stream()
                .filter(f -> FileConstant.FILE_OSS.equalsIgnoreCase(f.getFileSourceType()))
                .filter(f -> Boolean.TRUE.equals(FileUploadUtils.fileExists(f)))
                .filter(f -> !privateRead || OssUtil.isPrivate(f.getFileStoragePath()))
                .findFirst().orElse(null);
    }

    private SysFile register(String md5, String fileName, long bytes, Integer objType, boolean privateRead) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String ext = FileNameUtil.extName(fileName).toLowerCase();
        SysFile file = new SysFile();
        file.setFileId(IdWorker.getId());
        file.setFileRealName(fileName);
        file.setFileSize(FileUtil.readableFileSize(bytes));
        file.setMd5Code(md5);
        file.setFileExt(ext);
        file.setFileSourceType(FileConstant.FILE_OSS);
        file.setPrivateRead(privateRead ? 1 : 0);
        file.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        String name = privateRead ? md5 + "_" + file.getFileId() : md5;
        file.setFileStoragePath(FileUploadUtils.getOssFinalPath(user.getTenantId(), user.getOrgId(), objType) + name + "." + ext);
        sysFileMapper.insert(file);
        return file;
    }

    private static void upload(Path local, String key, boolean privateRead) throws IOException {
        String contentType = ContentTypeUtils.getContentType(key);
        try (InputStream in = Files.newInputStream(local)) {
            if (privateRead) {
                OssUtil.uploadPrivate(in, key, contentType);
            } else {
                OssUtil.doUpload(in, key, contentType);
            }
        }
    }
}
