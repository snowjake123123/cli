package com.huake.erp.flashnote.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.huake.erp.flashnote.entity.FlashNoteConfig;
import com.huake.erp.flashnote.service.FlashNoteAdvisorService;
import com.huake.erp.flashnote.service.FlashNoteAuditService;
import com.huake.erp.flashnote.service.FlashNoteConfigService;
import com.huake.erp.flashnote.service.FlashNoteIngestService;
import com.huake.erp.flashnote.service.FlashNoteLinkService;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.flashnote.service.FlashNotePointsService;
import com.huake.erp.flashnote.service.FlashNoteQueryService;
import com.huake.erp.flashnote.service.FlashNoteService;
import com.huake.erp.flashnote.service.FlashNoteTranscriptService;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.service.voice.VoiceprintPeopleService;
import com.huake.erp.flashnote.service.voice.VoiceprintPhraseVerifier;
import com.huake.erp.flashnote.service.voice.VoiceprintService;
import com.huake.erp.flashnote.vo.req.FlashNoteBindReq;
import com.huake.erp.flashnote.vo.req.FlashNoteImportReq;
import com.huake.erp.flashnote.vo.req.FlashNotePageReq;
import com.huake.erp.flashnote.vo.req.FlashNoteRelateReq;
import com.huake.erp.flashnote.vo.req.FlashNoteRenameReq;
import com.huake.erp.flashnote.vo.req.FlashNoteSpeakerVoiceprintReq;
import com.huake.erp.flashnote.vo.req.FlashNoteUploadReq;
import com.huake.erp.flashnote.vo.resp.FlashNoteAuditResp;
import com.huake.erp.flashnote.vo.resp.FlashNoteCardResp;
import com.huake.erp.flashnote.vo.resp.FlashNoteDetailResp;
import com.huake.erp.flashnote.vo.resp.FlashNotePointsResp;
import com.huake.erp.flashnote.vo.resp.FlashNoteImportTokenResp;
import com.huake.erp.flashnote.vo.resp.FlashNoteTargetResp;
import com.huake.erp.flashnote.vo.resp.FlashNoteVoiceprintResp;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import cn.hutool.core.util.StrUtil;

/**
 * AI 云记（录音 + AI 转写 + 纪要 + 归档）。
 *
 * <p>权限两层，都在服务端校验：<br>
 * 按钮权限——除了「我的声纹」三个接口，其余都要求有「AI 云记」菜单（{@code ai:note:list}）；
 * 录音、导入、删除、声纹库管理、存储策略再各自要求对应的按钮权限。<br>
 * 数据权限——按 noteId 的读写由 {@link FlashNotePermissionService#loadViewable} / {@code loadEditable} 把关
 * （在各个 Service 里调用）。</p>
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Api(tags = "AI 云记")
@RestController
@RequestMapping("/flash-note")
public class FlashNoteController {
    private static final Pattern SEGMENT_FIELD = Pattern.compile("^file_(\\d+)$");

    @Resource
    private FlashNotePointsService pointsService;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteIngestService ingestService;
    @Resource
    private FlashNoteQueryService queryService;
    @Resource
    private FlashNoteService flashNoteService;
    @Resource
    private FlashNoteLinkService linkService;
    @Resource
    private FlashNoteTranscriptService transcriptService;
    @Resource
    private FlashNoteAdvisorService advisorService;
    @Resource
    private FlashNoteAuditService auditService;
    @Resource
    private FlashNoteConfigService configService;
    @Resource
    private FlashNoteRelationService relationService;
    @Resource
    private VoiceprintService voiceprintService;
    @Resource
    private VoiceprintPhraseVerifier phraseVerifier;
    @Resource
    private VoiceprintPeopleService voiceprintPeopleService;

    /**
     * 录音前预检。
     *
     * @param contextType 关联业务类型
     * @param contextId 关联对象 ID
     * @param response 预检响应
     * @return 录音配置、余额与分段上限
     */
    @ApiOperation("录音前预检：提前校验录音权限与关联对象数据权限，并一次性返回转写模式、切段秒数、积分余额与积分够不够开始录音")
    @GetMapping("/record/preflight")
    public BaseResult<Map<String, Object>> recordPreflight(
            @RequestParam(value = "contextType", required = false) String contextType,
            @RequestParam(value = "contextId", required = false) Long contextId,
            HttpServletResponse response) {
        permissionService.requireWritable();
        if (response != null) {
            response.setHeader("Cache-Control", "no-store");
        }
        require(FlashNotePermissionService.PERM_RECORD, "录音");
        if (StrUtil.isNotBlank(contextType) || contextId != null) {
            relationService.resolveForLink(contextType, contextId);
        }
        FlashNoteConfig config = configService.getOrCreate();
        // 开始录音要够录完后整理 1 分钟的录音；积分平台暂不可用时余额返回空、不拦录音
        FlashNotePointsResp pts = pointsService.beforeStart();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("canRecord", Boolean.TRUE);
        result.put("transcribeMode", config.getTranscribeMode());
        result.put("chunkSeconds", config.getChunkSeconds());
        result.put("balance", pts.getBalance());
        result.put("pointsShort", Boolean.TRUE.equals(pts.getFinalShort()));
        result.put("maxParts", FlashNoteIngestService.MAX_PARTS);
        return BaseResult.ofSuccess(result);
    }

    /**
     * APP 录音。
     *
     * @param request 分段文件请求
     * @param req 业务参数
     * @return 新建云记详情
     */
    @ApiOperation("APP 录音：上传录音文件，后台转写并生成纪要")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResult<FlashNoteDetailResp> upload(MultipartHttpServletRequest request, @ModelAttribute FlashNoteUploadReq req) {
        permissionService.requireWritable();
        require(FlashNotePermissionService.PERM_RECORD, "录音");
        return BaseResult.ofSuccess(queryService.refreshed(ingestService.upload(extractUploadFiles(request), req)));
    }

    /**
     * 兼容单/多同名 file 字段及移动端 plus.uploader 按段命名的 file_0、file_1... 字段，按序号拼接。
     */
    static List<MultipartFile> extractUploadFiles(MultipartHttpServletRequest request) {
        List<MultipartFile> files = new ArrayList<>();
        if (request == null) {
            return files;
        }
        List<MultipartFile> base = request.getFiles("file");
        if (base != null && !base.isEmpty()) {
            files.addAll(base);
        }
        record IndexedFiles(int index, List<MultipartFile> parts) {
        }
        List<IndexedFiles> indexed = new ArrayList<>();
        request.getMultiFileMap().forEach((name, parts) -> {
            Matcher matcher = SEGMENT_FIELD.matcher(name);
            if (matcher.matches() && parts != null && !parts.isEmpty()) {
                indexed.add(new IndexedFiles(Integer.parseInt(matcher.group(1)), parts));
            }
        });
        indexed.sort(Comparator.comparingInt(IndexedFiles::index));
        for (IndexedFiles item : indexed) {
            files.addAll(item.parts());
        }
        return files;
    }

    /**
     * 取直传 OSS 的临时凭证（只能写一个对象）。
     *
     * @param purpose 录音或导入用途
     * @param fileName 文件名
     * @param objectKey 续期对象键
     * @return 直传凭证
     */
    @ApiOperation("取直传 OSS 的临时凭证（只能写一个对象）：purpose=RECORD 网页录音 / IMPORT 导入音视频；续期带 objectKey")
    @GetMapping("/import/token")
    public BaseResult<FlashNoteImportTokenResp> importToken(
            @RequestParam(value = "purpose", required = false, defaultValue = FlashNoteIngestService.PURPOSE_IMPORT) String purpose,
            @RequestParam("fileName") String fileName,
            @RequestParam(value = "objectKey", required = false) String objectKey) {
        permissionService.requireWritable();
        view();
        return BaseResult.ofSuccess(ingestService.token(purpose, fileName, objectKey));
    }

    /**
     * 提交已直传到 OSS 的录音或音视频（视频先抽音轨）。
     *
     * @param req 业务参数
     * @return 导入结果详情
     */
    @ApiOperation("提交已直传到 OSS 的录音或音视频（视频先抽音轨）")
    @PostMapping("/import")
    public BaseResult<FlashNoteDetailResp> importFile(@RequestBody FlashNoteImportReq req) {
        permissionService.requireWritable();
        view();
        return BaseResult.ofSuccess(queryService.refreshed(ingestService.submit(req)));
    }

    /**
     * 边录边转。
     *
     * @param file 音频文件
     * @param recordingId 录音会话 ID
     * @param seq 分段序号
     * @param durationSec 音频时长（秒）
     * @param recordedSec 到这一段为止已录的总时长（秒），旧版客户端不传
     * @return 分段转写结果
     */
    @ApiOperation("边录边转：上传一段录音，立即返回该段文字")
    @PostMapping(value = "/chunk", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResult<Map<String, Object>> chunk(@RequestParam("file") MultipartFile file,
                                                 @RequestParam(value = "recordingId", required = false) String recordingId,
                                                 @RequestParam(value = "seq", required = false, defaultValue = "0") Integer seq,
                                                 @RequestParam(value = "durationSec", required = false, defaultValue = "0") Integer durationSec,
                                                 @RequestParam(value = "recordedSec", required = false) Integer recordedSec) {
        permissionService.requireWritable();
        require(FlashNotePermissionService.PERM_RECORD, "录音");
        return BaseResult.ofSuccess(transcriptService.transcribeChunk(file, recordingId, seq, durationSec, recordedSec));
    }

    @ApiOperation("列表")
    @PostMapping("/page")
    public BaseResult<IPage<FlashNoteCardResp>> page(@RequestBody FlashNotePageReq req) {
        view();
        return BaseResult.ofSuccess(queryService.page(req));
    }

    @ApiOperation("详情")
    @GetMapping("/detail/{noteId}")
    public BaseResult<FlashNoteDetailResp> detail(@PathVariable("noteId") Long noteId) {
        view();
        return BaseResult.ofSuccess(queryService.detail(noteId));
    }

    @ApiOperation("处理进度（详情页轮询用）")
    @GetMapping("/status/{noteId}")
    public BaseResult<Map<String, Object>> status(@PathVariable("noteId") Long noteId) {
        view();
        return BaseResult.ofSuccess(queryService.status(noteId));
    }

    @ApiOperation("积分：企业余额；传录音时长时同时返回预计消耗（录音页显示）")
    @GetMapping("/points")
    public BaseResult<FlashNotePointsResp> points(@RequestParam(value = "durationSec", required = false) Integer durationSec) {
        view();
        return BaseResult.ofSuccess(pointsService.overview(durationSec));
    }

    /**
     * 概览。
     *
     * @param keyword 关键词
     * @param contextType 关联业务类型
     * @param onlyMine 是否只看本人记录
     * @param beginDate 起始日期
     * @param endDate 结束日期
     * @param relateState 关联状态
     * @return 当前筛选范围内的状态计数
     */
    @ApiOperation("概览")
    @GetMapping("/overview")
    public BaseResult<Map<String, Object>> overview(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "contextType", required = false) String contextType,
            @RequestParam(value = "onlyMine", required = false) Boolean onlyMine,
            @RequestParam(value = "beginDate", required = false) String beginDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "relateState", required = false) String relateState) {
        view();
        FlashNotePageReq filters = new FlashNotePageReq();
        filters.setKeyword(keyword);
        filters.setContextType(contextType);
        filters.setOnlyMine(onlyMine);
        filters.setBeginDate(beginDate);
        filters.setEndDate(endDate);
        filters.setRelateState(relateState);
        return BaseResult.ofSuccess(queryService.overview(filters));
    }

    @ApiOperation("某个业务对象下的云记（业务详情里的「关联 AI 云记」「AI 纪要」）")
    @GetMapping("/by-object")
    public BaseResult<List<FlashNoteCardResp>> byObject(@RequestParam("objectType") String objectType,
                                                        @RequestParam(value = "objectId", required = false) Long objectId) {
        FlashNotePermissionService.requireOrgUser();
        return BaseResult.ofSuccess(queryService.byObject(objectType, objectId));
    }

    /**
     * 关联业务对象。
     *
     * @param req 业务参数
     * @return 更新后的详情
     */
    @ApiOperation("关联业务对象")
    @PostMapping("/relate")
    public BaseResult<FlashNoteDetailResp> relate(@RequestBody FlashNoteRelateReq req) {
        permissionService.requireWritable();
        view();
        linkService.relate(req);
        return BaseResult.ofSuccess(queryService.refreshed(req.getNoteId()));
    }

    /**
     * 取消关联。
     *
     * @param noteId 云记 ID
     * @param relationId 关联行 ID
     * @return 操作结果
     */
    @ApiOperation("取消关联")
    @PostMapping("/unrelate")
    public BaseResult<Void> unrelate(@RequestParam("noteId") Long noteId, @RequestParam("relationId") Long relationId) {
        permissionService.requireWritable();
        view();
        linkService.unrelate(noteId, relationId);
        return BaseResult.ofSuccess(null);
    }

    /**
     * 给说话人改名。
     *
     * @param req 业务参数
     * @return 操作结果
     */
    @ApiOperation("给说话人改名")
    @PostMapping("/bind-speaker")
    public BaseResult<Void> bindSpeaker(@RequestBody FlashNoteBindReq req) {
        permissionService.requireWritable();
        view();
        flashNoteService.renameSpeaker(req);
        return BaseResult.ofSuccess(null);
    }

    /**
     * 重试 / 重新生成纪要（放回后台处理，立即返回）。
     *
     * @param noteId 云记 ID
     * @return 更新后的详情
     */
    @ApiOperation("重试 / 重新生成纪要（放回后台处理，立即返回）")
    @PostMapping("/regenerate/{noteId}")
    public BaseResult<FlashNoteDetailResp> regenerate(@PathVariable("noteId") Long noteId) {
        permissionService.requireWritable();
        view();
        flashNoteService.regenerate(noteId);
        return BaseResult.ofSuccess(queryService.refreshed(noteId));
    }

    /**
     * 改标题（只有记录人本人可以改）。
     *
     * @param req 业务参数
     * @return 操作结果
     */
    @ApiOperation("改标题（只有记录人本人可以改）")
    @PostMapping("/rename")
    public BaseResult<Void> rename(@RequestBody FlashNoteRenameReq req) {
        permissionService.requireWritable();
        view();
        flashNoteService.rename(req.getNoteId(), req.getTitle());
        return BaseResult.ofSuccess(null);
    }

    /**
     * 删除云记（只有记录人本人可以删；录音、逐字稿、纪要一并删除）。
     *
     * @param noteId 云记 ID
     * @return 操作结果
     */
    @ApiOperation("删除云记（只有记录人本人可以删；录音、逐字稿、纪要一并删除）")
    @DeleteMapping("/{noteId}")
    public BaseResult<Void> delete(@PathVariable("noteId") Long noteId) {
        permissionService.requireWritable();
        require(FlashNotePermissionService.PERM_DELETE, "删除云记");
        flashNoteService.delete(noteId);
        return BaseResult.ofSuccess(null);
    }

    @ApiOperation("智能顾问：当前建议（不提交新的生成、不扣积分）；生成中返回 generating，上次失败带 error，没生成过返回空，纪要之后重新生成过时 stale 为 true")
    @GetMapping("/advisor/{noteId}")
    public BaseResult<Map<String, Object>> advisor(@PathVariable("noteId") Long noteId) {
        view();
        return BaseResult.ofSuccess(advisorService.stored(noteId));
    }

    /**
     * 智能顾问。
     *
     * @param noteId 云记 ID
     * @return 生成的顾问建议
     */
    @ApiOperation("智能顾问：生成建议（提交 AI 任务，积分记在点生成的人名下，完成后覆盖已保存的建议；最多等 90 秒，没完成返回 generating）")
    @PostMapping("/advisor/{noteId}")
    public BaseResult<Map<String, Object>> advisorGenerate(@PathVariable("noteId") Long noteId) {
        permissionService.requireWritable();
        view();
        return BaseResult.ofSuccess(advisorService.generate(noteId));
    }

    @ApiOperation("一条云记的操作记录")
    @GetMapping("/audit/list")
    public BaseResult<List<FlashNoteAuditResp>> auditList(@RequestParam("noteId") Long noteId) {
        view();
        return BaseResult.ofSuccess(auditService.list(permissionService.loadViewable(noteId).getNoteId()));
    }

    @ApiOperation("关联业务：当前用户有权限、且支持关联 AI 云记的业务")
    @GetMapping("/relation/types")
    public BaseResult<List<Map<String, String>>> relationTypes() {
        view();
        return BaseResult.ofSuccess(relationService.availableTypes().stream()
                .map(t -> Map.of("value", t.name(), "label", t.getLabel())).toList());
    }

    @ApiOperation("关联对象：不带关键字返回数据权限范围内最近 10 条，带关键字搜索")
    @GetMapping("/target/search")
    public BaseResult<List<FlashNoteTargetResp>> searchTarget(@RequestParam("objectType") String objectType,
                                                              @RequestParam(value = "keyword", required = false) String keyword) {
        view();
        return BaseResult.ofSuccess(relationService.targets(objectType, keyword));
    }

    @ApiOperation("读取存储策略")
    @GetMapping("/config")
    public BaseResult<FlashNoteConfig> getConfig() {
        view();
        return BaseResult.ofSuccess(configService.getOrCreate());
    }

    /**
     * 保存存储策略。
     *
     * @param req 业务参数
     * @return 保存后的配置
     */
    @ApiOperation("保存存储策略")
    @PostMapping("/config")
    public BaseResult<FlashNoteConfig> saveConfig(@RequestBody FlashNoteConfig req) {
        permissionService.requireWritable();
        require(FlashNotePermissionService.PERM_CONFIG, "存储策略");
        return BaseResult.ofSuccess(configService.save(req));
    }

    @ApiOperation("声纹库列表")
    @GetMapping("/voiceprint/list")
    public BaseResult<List<FlashNoteVoiceprintResp>> voiceprintList(@RequestParam(value = "keyword", required = false) String keyword) {
        require(FlashNotePermissionService.PERM_VOICEPRINT, "声纹库管理");
        return BaseResult.ofSuccess(voiceprintService.list(keyword));
    }

    @ApiOperation("声纹库：可以替谁登记声纹（AI 云记数据权限范围内同事的用户 id，当前用户排第一）")
    @GetMapping("/voiceprint/people")
    public BaseResult<List<Long>> voiceprintPeople() {
        require(FlashNotePermissionService.PERM_VOICEPRINT, "声纹库管理");
        return BaseResult.ofSuccess(voiceprintPeopleService.candidateIds());
    }

    /**
     * 声纹库。
     *
     * @param file 音频文件
     * @param userId 声纹所属用户 ID
     * @param deptId 所属部门 ID
     * @param phraseToken 朗读校验令牌
     * @return 登记后的声纹
     */
    @ApiOperation("声纹库：朗读登记声纹（默认自己，也可以替数据权限范围内的同事登记）")
    @PostMapping(value = "/voiceprint/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResult<FlashNoteVoiceprintResp> voiceprintRegister(@RequestParam("file") MultipartFile file,
                                                                  @RequestParam(value = "userId", required = false) Long userId,
                                                                  @RequestParam(value = "deptId", required = false) Long deptId,
                                                                  @RequestParam("phraseToken") String phraseToken) {
        permissionService.requireWritable();
        require(FlashNotePermissionService.PERM_VOICEPRINT, "声纹库管理");
        return BaseResult.ofSuccess(voiceprintService.register(file, userId, deptId, phraseToken));
    }

    /**
     * 把云记里的说话人登记进声纹库。
     *
     * @param req 业务参数
     * @return 登记后的声纹
     */
    @ApiOperation("把云记里的说话人登记进声纹库")
    @PostMapping("/voiceprint/register-from-speaker")
    public BaseResult<FlashNoteVoiceprintResp> voiceprintRegisterFromSpeaker(@RequestBody FlashNoteSpeakerVoiceprintReq req) {
        permissionService.requireWritable();
        require(FlashNotePermissionService.PERM_VOICEPRINT, "声纹库管理");
        return BaseResult.ofSuccess(voiceprintService.registerFromSpeaker(req.getNoteId(),
                req.getSpeakerKey(), req.getUserId(), req.getUserName()));
    }

    /**
     * 删除声纹。
     *
     * @param id 声纹记录 ID
     * @return 操作结果
     */
    @ApiOperation("删除声纹")
    @DeleteMapping("/voiceprint/{id}")
    public BaseResult<Void> voiceprintDelete(@PathVariable("id") Long id) {
        permissionService.requireWritable();
        require(FlashNotePermissionService.PERM_VOICEPRINT, "声纹库管理");
        voiceprintService.delete(id);
        return BaseResult.ofSuccess(null);
    }

    /**
     * 声纹登记。
     *
     * @return 朗读内容和校验令牌
     */
    @ApiOperation("声纹登记：取一段朗读文本（每次随机，10 分钟有效，用一次作废，只有取的人能用）")
    @GetMapping("/voiceprint/phrase")
    public BaseResult<Map<String, String>> voiceprintPhrase() {
        permissionService.requireWritable();
        return BaseResult.ofSuccess(phraseVerifier.issue());
    }

    @ApiOperation("我的声纹（个人中心，不需要 AI 云记菜单权限）")
    @GetMapping("/voiceprint/mine")
    public BaseResult<FlashNoteVoiceprintResp> myVoiceprint() {
        return BaseResult.ofSuccess(voiceprintService.mine());
    }

    /**
     * 朗读登记我自己的声纹。
     *
     * @param file 音频文件
     * @param phraseToken 朗读校验令牌
     * @return 登记后的声纹
     */
    @ApiOperation("朗读登记我自己的声纹")
    @PostMapping(value = "/voiceprint/mine", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResult<FlashNoteVoiceprintResp> registerMyVoiceprint(@RequestParam("file") MultipartFile file,
                                                                    @RequestParam("phraseToken") String phraseToken) {
        permissionService.requireWritable();
        return BaseResult.ofSuccess(voiceprintService.registerMine(file, phraseToken));
    }

    /**
     * 删除我自己的声纹。
     *
     * @return 操作结果
     */
    @ApiOperation("删除我自己的声纹")
    @DeleteMapping("/voiceprint/mine")
    public BaseResult<Void> deleteMyVoiceprint() {
        permissionService.requireWritable();
        voiceprintService.deleteMine();
        return BaseResult.ofSuccess(null);
    }

    private void view() {
        permissionService.require(FlashNotePermissionService.PERM_VIEW, "AI 云记");
    }

    /**
     * 要求有「AI 云记」菜单和某个按钮权限。
     */
    private void require(String permission, String action) {
        view();
        permissionService.require(permission, action);
    }
}
