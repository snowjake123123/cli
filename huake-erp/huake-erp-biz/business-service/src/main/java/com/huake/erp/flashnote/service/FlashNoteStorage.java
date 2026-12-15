package com.huake.erp.flashnote.service;

import cn.hutool.core.util.IdUtil;
import com.huake.erp.common.tools.util.ContentTypeUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.ServerFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.model.base.constants.PrivateFilePaths;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI 云记的文件，按《文件存储标准》分两类：
 * <ul>
 *   <li><b>正式录音</b>：登记 sys_file（私有读）并关联到云记（sys_file_related，obj_type=FLASH_NOTE），计入租户空间，
 *   按 MD5 去重；删除云记、录音到期时解除关联，没有其他引用的文件随之删除。存了没关联上的（建云记失败等）由孤儿清理回收。</li>
 *   <li><b>临时文件</b>：浏览器直传的对象、待抽音轨的原视频、边录边转的分段，放在 temp/private/flash-note/{tenantId}/{orgId}/ 下（通用文件接口碰不到），
 *   用完即删，残留的由临时目录清理任务兜底。</li>
 * </ul>
 * 对象都是私有读，播放和交给 AI 转写都用限时签名地址。
 *
 * @author kian
 * @since 2026-11-20
 */
@Component
public class FlashNoteStorage {
    private static final String TEMP_DIR = PrivateFilePaths.TEMP_ROOT + "flash-note/";
    private static final Integer OBJ_TYPE = FileObjTypeEnum.FLASH_NOTE.getObjType();
    /**
     * 播放地址有效期：长会议可能断断续续听很久
     */
    private static final long PLAY_SECONDS = 6 * 3600L;
    /**
     * 交给 AI 转写、ffmpeg 抽音轨的地址有效期：任务可能排队
     */
    private static final long FETCH_SECONDS = 12 * 3600L;

    @Resource
    private ServerFileService serverFileService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService fileRelatedService;

    /**
     * 云记的正式录音。
     *
     * @param key   OSS key
     * @param ext   格式
     * @param bytes 字节数
     */
    @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
    public record Audio(String key, String ext, long bytes) {
    }

    /**
     * 当前身份下新的临时对象 key。
     *
     * @param ext 扩展名
     * @return key
     */
    public String newTempKey(String ext) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return TEMP_DIR + user.getTenantId() + "/" + user.getOrgId() + "/" + IdUtil.fastSimpleUUID() + "." + ext;
    }

    /**
     * 租户存储空间已满时拒绝（新录音、新直传前调用）。
     */
    public void requireCapacity() {
        serverFileService.requireCapacity();
    }

    /**
     * 存成正式录音（须在事务外调用，见 {@link ServerFileService#store}）。
     *
     * @param local    本地文件
     * @param fileName 文件名（扩展名即存储格式）
     * @return 已登记、待关联的文件
     * @throws IOException 读本地文件失败
     */
    public SysFile store(Path local, String fileName) throws IOException {
        return serverFileService.store(local, fileName, OBJ_TYPE);
    }

    /**
     * 登记录音并关联到云记，须与写云记在同一事务。
     *
     * @param file   {@link #store} 的结果
     * @param noteId 云记
     */
    public void relate(SysFile file, Long noteId) {
        serverFileService.relate(file, OBJ_TYPE, noteId);
    }

    /**
     * 解除云记对录音的引用；没有其他引用的文件随之删除（事务提交后删对象）。
     *
     * @param noteId 云记
     */
    public void release(Long noteId) {
        sysFileService.batchDeleteFilesByObjIdsAndType(List.of(noteId), OBJ_TYPE);
    }

    /**
     * 云记的正式录音；还没有或已清理返回 null。
     *
     * @param note 云记
     * @return 录音
     */
    public Audio audio(FlashNote note) {
        // 已清理的不算；按云记、文件、业务类型一起查：关联丢了也算没有录音
        SysFile file = note.getAudioFileId() == null || Boolean.TRUE.equals(note.getAudioCleaned()) ? null
                : fileRelatedService.getRelatedFile(OBJ_TYPE, note.getNoteId(), note.getAudioFileId());
        return file == null ? null : new Audio(file.getFileStoragePath(), file.getFileExt(), file.getFileBytes());
    }

    /**
     * 一批云记里录音可用的（按「云记 + 文件 + 业务类型」有有效关联，与 {@link #audio} 同一判断）。
     *
     * @param notes 云记
     * @return 录音可用的云记 id
     */
    public Set<Long> withAudio(Collection<FlashNote> notes) {
        Map<Long, Long> files = notes.stream().filter(n -> n.getAudioFileId() != null && !Boolean.TRUE.equals(n.getAudioCleaned()))
                .collect(Collectors.toMap(FlashNote::getNoteId, FlashNote::getAudioFileId));
        return fileRelatedService.getLiveRelations(OBJ_TYPE, files.keySet()).stream()
                .filter(r -> r.getFileId().equals(files.get(r.getObjId())))
                .map(SysFileRelated::getObjId).collect(Collectors.toSet());
    }

    /**
     * 写临时对象（私有读）。
     *
     * @param input 内容
     * @param key   {@link #newTempKey} 生成的 key
     */
    public void upload(InputStream input, String key) {
        OssUtil.uploadPrivate(input, key, ContentTypeUtils.getContentType(key));
    }

    /**
     * 服务端复制出客户端凭证写不到的私有快照。
     *
     * @param source 源对象
     * @param target 目标对象
     * @param size   源对象字节数（复制前核对）
     */
    public void copyPrivate(String source, String target, long size) {
        OssUtil.copyPrivate(source, target, ContentTypeUtils.getContentType(target), size);
    }

    /**
     * 对象大小，不存在返回 -1。
     *
     * @param key key
     * @return 字节数
     */
    public long size(String key) {
        return OssUtil.objectSize(key);
    }

    /**
     * 给浏览器播放的限时地址（支持 Range，可以拖动进度，不用整段下载）。
     *
     * @param key key
     * @return 地址
     */
    public String playUrl(String key) {
        return OssUtil.privateUrl(key, PLAY_SECONDS);
    }

    /**
     * 给 AI 转写、ffmpeg 读取的限时地址。
     *
     * @param key key
     * @return 地址
     */
    public String fetchUrl(String key) {
        return OssUtil.privateUrl(key, FETCH_SECONDS);
    }

    /**
     * 对象开头的若干字节。
     *
     * @param key   key
     * @param bytes 字节数
     * @return 内容
     * @throws IOException 读取失败
     */
    public byte[] head(String key, int bytes) throws IOException {
        return OssUtil.readHead(key, bytes);
    }

    /**
     * 流式下载到临时文件（调用方用完删除）。
     *
     * @param key key
     * @return 临时文件
     * @throws IOException 下载失败
     */
    public Path download(String key) throws IOException {
        Path file = Files.createTempFile("flash-note-", "." + FlashNoteAudioFormat.extOf(key));
        try {
            OssUtil.downloadTo(key, file);
            return file;
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(file);
            throw e;
        }
    }

    /**
     * 删除临时对象；失败抛异常。
     *
     * @param key key（空则忽略）
     */
    public void delete(String key) {
        if (key != null && !key.isEmpty()) {
            OssUtil.deleteObjects(Collections.singletonList(key));
        }
    }
}
