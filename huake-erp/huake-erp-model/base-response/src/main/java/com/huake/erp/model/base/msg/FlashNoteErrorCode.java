package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * AI 云记错误码（96000 ~ 96099）
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/flashnote.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/flashnote_en.properties
 *
 * @author kian
 * @since 2026-11-20
 */
public interface FlashNoteErrorCode extends BaseErrorCode {

    ErrorCodeModel NOTE_ID_REQUIRED = new ErrorCodeModel(96001, "AI 云记id不能为空");
    ErrorCodeModel NOTE_NOT_VIEWABLE = new ErrorCodeModel(96002, "AI 云记不存在，或你没有查看权限");
    ErrorCodeModel NOTE_NOT_EDITABLE = new ErrorCodeModel(96003, "AI 云记不存在，或你没有修改权限（记录人须在你的角色数据权限范围内）");
    ErrorCodeModel NO_PERMISSION = new ErrorCodeModel(96004, "没有「{0}」的权限，请联系管理员在角色权限里开通");
    ErrorCodeModel AI_REJECTED = new ErrorCodeModel(96005, "{0}");
    ErrorCodeModel RECORDING_EMPTY = new ErrorCodeModel(96010, "录音文件为空，请重新录制");
    ErrorCodeModel RECORDING_SAVE_FAILED = new ErrorCodeModel(96011, "录音保存失败，请重试");
    ErrorCodeModel UPLOAD_EXPIRED = new ErrorCodeModel(96012, "上传已过期，请重新开始");
    ErrorCodeModel UPLOAD_EXPIRED_OR_SUBMITTED = new ErrorCodeModel(96013, "上传已过期或已经提交过，请重新开始");
    ErrorCodeModel FILE_FORMAT_UNSUPPORTED = new ErrorCodeModel(96014, "不支持的文件格式：{0}");
    ErrorCodeModel UPLOAD_INCOMPLETE = new ErrorCodeModel(96015, "文件还没有上传完，请稍后重试");
    ErrorCodeModel VIDEO_TOO_LARGE = new ErrorCodeModel(96016, "视频文件不能超过 10GB");
    ErrorCodeModel AUDIO_TOO_LARGE = new ErrorCodeModel(96017, "音频文件不能超过 2GB");
    ErrorCodeModel RECORDING_TOO_LARGE = new ErrorCodeModel(96018, "录音文件不能超过 {0}MB");
    ErrorCodeModel VIDEO_UNSUPPORTED = new ErrorCodeModel(96019, "不支持的视频文件，请导入 mp4、mov 等视频文件本身");
    ErrorCodeModel SUBMITTING = new ErrorCodeModel(96020, "正在提交，请稍候");
    ErrorCodeModel FILE_READ_FAILED = new ErrorCodeModel(96021, "读取录音文件失败，请重试");
    ErrorCodeModel LIVE_TRANSCRIBE_OFF = new ErrorCodeModel(96022, "当前设置为录完再转写，未开启边录边转写");
    ErrorCodeModel RECORDING_TOO_MANY_PARTS = new ErrorCodeModel(96023, "暂停次数太多（最多 {0} 段），请分成几条云记录");
    ErrorCodeModel RECORDING_MERGE_FAILED = new ErrorCodeModel(96024, "录音合并失败：{0}");
    ErrorCodeModel LIVE_POINTS_RESERVED = new ErrorCodeModel(96025, "积分不多，已停止实时转写，留给录完后生成全文和纪要");
    ErrorCodeModel SUMMARY_NOT_READY = new ErrorCodeModel(96030, "纪要还没有生成，稍后再试");
    ErrorCodeModel ADVICE_FORMAT_INVALID = new ErrorCodeModel(96031, "AI 返回的建议格式有误，请重新生成");
    ErrorCodeModel ADVISOR_UPGRADING = new ErrorCodeModel(96032, "系统功能正在升级，此功能暂时不可用，给您带来的不便敬请谅解！");
    ErrorCodeModel SPEAKER_NOT_FOUND = new ErrorCodeModel(96040, "说话人不存在");
    ErrorCodeModel TEXT_CLEANED = new ErrorCodeModel(96041, "转写已按存储策略清理，无法重新生成纪要");
    ErrorCodeModel AUDIO_CLEANED = new ErrorCodeModel(96042, "录音已清理，无法重新转写");
    ErrorCodeModel NO_SPEECH = new ErrorCodeModel(96045, "录音中未识别到有效语音，请重新录音");
    ErrorCodeModel PROCESSING = new ErrorCodeModel(96043, "正在处理中，请稍候");
    ErrorCodeModel RELATION_TARGET_REQUIRED = new ErrorCodeModel(96050, "请选择要关联的对象");
    ErrorCodeModel RELATION_NOT_FOUND = new ErrorCodeModel(96051, "关联记录不存在");
    ErrorCodeModel RELATION_TARGET_NOT_ACCESSIBLE = new ErrorCodeModel(96052, "关联对象不存在，或不在你的数据权限范围内");
    ErrorCodeModel RELATION_TYPE_UNSUPPORTED = new ErrorCodeModel(96053, "不支持的关联业务");
    ErrorCodeModel USER_NOT_FOUND = new ErrorCodeModel(96060, "找不到这个用户");
    ErrorCodeModel PERSON_REQUIRED = new ErrorCodeModel(96061, "请选择用户或填写姓名");
    ErrorCodeModel VOICEPRINT_PERSON_OUT_OF_SCOPE = new ErrorCodeModel(96062, "只能给你有权限查看的同事登记声纹");
    ErrorCodeModel VOICEPRINT_DEPT_INVALID = new ErrorCodeModel(96063, "所选部门不是这个人所在的部门");
    ErrorCodeModel PHRASE_EXPIRED = new ErrorCodeModel(96064, "朗读文本已过期，请换一段重新朗读");
    ErrorCodeModel VOICEPRINT_FAILED = new ErrorCodeModel(96065, "声纹登记失败：{0}");
    ErrorCodeModel PHRASE_MISMATCH = new ErrorCodeModel(96066, "登记失败：朗读的内容和给出的文字不一致，请按文字重新朗读");
    ErrorCodeModel ACCOUNT_NAME_MISSING = new ErrorCodeModel(96067, "这个账号还没有姓名，请先在个人信息里补齐姓名再录入声纹");
    ErrorCodeModel SPEAKER_NO_VOICEPRINT = new ErrorCodeModel(96068, "这位说话人的录音已清理或说话太少，取不到声纹，请改用朗读登记");
    ErrorCodeModel SAMPLE_REQUIRED = new ErrorCodeModel(96069, "请先录制或选择一段录音");
    ErrorCodeModel NO_CLEAR_VOICE = new ErrorCodeModel(96070, "没有识别到清晰的人声，请靠近麦克风、连续说话 5 秒以上再试");
    ErrorCodeModel SAMPLE_TOO_SHORT = new ErrorCodeModel(96071, "取样太短，声纹不稳定：请连续说话 5 秒以上再保存");
    ErrorCodeModel SAMPLE_TOO_LONG = new ErrorCodeModel(96075, "朗读录音不能超过 60 秒，请读完给出的文字就结束录音");
    ErrorCodeModel SPEAKER_CHANGED = new ErrorCodeModel(96076, "这位说话人刚被修改过，请刷新后重新登记");
    ErrorCodeModel NOTE_NOT_OWNED = new ErrorCodeModel(96072, "只能修改或删除自己记录的 AI 云记");
    ErrorCodeModel TITLE_INVALID = new ErrorCodeModel(96073, "标题不能为空，最多 {0} 个字");
    ErrorCodeModel SWITCHED_ACCOUNT_READONLY = new ErrorCodeModel(96074, "切换账号状态下不支持新增、录音或修改 AI 云记");
}
