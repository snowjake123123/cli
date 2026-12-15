package com.huake.erp.model.base.msg;


import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 文件错误码41000-42999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/file.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/file_en.properties
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface FileErrorCode extends BaseErrorCode {

    ErrorCodeModel FILE_NOT_EXIST = new ErrorCodeModel(41000, "文件不存在");
    ErrorCodeModel FILE_EMPTY = new ErrorCodeModel(41001, "空文件无法上传");
    ErrorCodeModel FILE_NAME_TOO_LONG = new ErrorCodeModel(41002, "文件名太长");
    ErrorCodeModel FILE_SIZE_TOO_LARGE = new ErrorCodeModel(41003, "上传文件超出最大限制");
    ErrorCodeModel FILE_TYPE_UNKNOWN = new ErrorCodeModel(41004, "未知的文件存储方式");
    ErrorCodeModel FILE_ERROR = new ErrorCodeModel(41005, "文件已损坏！");
    ErrorCodeModel REL_FILE_NOT_EXIST = new ErrorCodeModel(41006, "关联文件不存在");
    ErrorCodeModel FILE_DOWNLOAD_ERROR = new ErrorCodeModel(41009, "文件下载错误！");
    ErrorCodeModel FILE_UPLOAD_ERROR = new ErrorCodeModel(41010,
            "当前文件名 : [{0}], 当前文件格式 : [{1}], 允许上传的文件格式 : [{2}]");
    ErrorCodeModel PLEASE_SPECIFY_BUSINESS_TYPE = new ErrorCodeModel(41011, "请指定上传文件业务类型");
    ErrorCodeModel PLEASE_SPECIFY_FILE = new ErrorCodeModel(41012, "请指定上传文件");
    ErrorCodeModel BUSINESS_PRIMARY_KEY_ID_CANNOT_BE_EMPTY = new ErrorCodeModel(41013, "业务主键id不能为空");
    ErrorCodeModel STREAM_FILE_UPLOAD_FAILED = new ErrorCodeModel(41014, "流文件上传失败");
    ErrorCodeModel STREAM_FILE_UPLOAD_FAILED_2 = new ErrorCodeModel(41015, "流文件上传失败！请检查minio配置是否正确");
    ErrorCodeModel MINIO_CONFIGURATION_IS_INCORRECT = new ErrorCodeModel(41016, "Minio配置有误，请检查");
    ErrorCodeModel FILE_UPLOAD_FAILED_CHECK_MINIO_CONFIGURATION = new ErrorCodeModel(41017, "文件上传失败！请检查minio配置是否正确");
    ErrorCodeModel FILE_UPLOAD_FAILED = new ErrorCodeModel(41018, "文件上传失败");
    ErrorCodeModel OSS_CONFIGURATION_IS_INCORRECT = new ErrorCodeModel(41019, "OSS配置有误，请检查");
    ErrorCodeModel OSS_FILE_REPLICATION_EXCEPTION = new ErrorCodeModel(41020, "OSS文件复制异常");
    ErrorCodeModel DIRECTORY_CREATION_FAILED = new ErrorCodeModel(41021, "目录创建失败");
    ErrorCodeModel PLEASE_SELECT_THE_FILE_YOU_NEED_TO_DOWNLOAD = new ErrorCodeModel(41022, "请选择需要下载的文件");
    ErrorCodeModel FILE_TO_BE_DOWNLOADED_DOES_NOT_EXIST = new ErrorCodeModel(41023, "要下载的文件不存在");
    ErrorCodeModel CHECK_FILE_MD5_EXCEPTION = new ErrorCodeModel(41024, "checkFileMd5 exception");
    ErrorCodeModel COMPLETE_MULTIPART_UPLOAD_EXCEPTION = new ErrorCodeModel(41025, "completeMultipartUpload exception");
    ErrorCodeModel FILE_FAILED_TO_BE_RENAMED = new ErrorCodeModel(41026, "文件重命名时失败");
    // TODO: 2025/12/12 待处理国际化
    ErrorCodeModel FILE_PREVIEW_ERROR = new ErrorCodeModel(41027, "文件预览错误！");
    ErrorCodeModel UNSUPPORTED_FILE_STORAGE_TYPE = new ErrorCodeModel(41028, "不支持的文件存储类型: {0}");
    ErrorCodeModel FILE_STREAM_GET_FAILED = new ErrorCodeModel(41029, "获取文件流失败: {0}");
    ErrorCodeModel E41030 = new ErrorCodeModel(41030, "获取文件访问URL失败: {0}");
    ErrorCodeModel FILE_DELETE_FAILED = new ErrorCodeModel(41031, "批量删除文件失败");

    ErrorCodeModel SIGNATURE_SELF_ONLY = new ErrorCodeModel(41040, "电子签名和本人确认仅允许真实登录账号本人操作，请退出检查他人账号后重试");
    ErrorCodeModel SIGNATURE_VERSION_IMMUTABLE = new ErrorCodeModel(41041, "签名版本不能直接修改，请重新上传并保存签名");
    ErrorCodeModel CERT_SIGNATURE_READ_ONLY = new ErrorCodeModel(41042, "确认凭证历史签名只读，不允许修改或删除");
    ErrorCodeModel SIGNATURE_REFERENCE_INVALID = new ErrorCodeModel(41043, "电子签名不属于本人或关联无效，请重新保存本人签名");


    /**
     * 历史源文件与数据库摘要不一致，禁止自动修复。
     */
    ErrorCodeModel FILE_REPAIR_CONTENT_MISMATCH = new ErrorCodeModel(41032, "文件摘要校验失败，已保留原数据，请查看处理日志");
    /**
     * 修复期间文件或业务引用发生变化，需重新预览。
     */
    ErrorCodeModel FILE_REPAIR_CONFLICT = new ErrorCodeModel(41033, "文件或引用已变化，请重新预览后重试");
    /**
     * 源文件不可读取，不能仅通过改数据库恢复。
     */
    ErrorCodeModel FILE_REPAIR_SOURCE_UNREADABLE = new ErrorCodeModel(41034, "无法读取源文件，已保留原数据，请查看处理日志");

    /**
     * 源文件已校验，但复制或保存阶段失败，可重新预览重试。
     */
    ErrorCodeModel FILE_REPAIR_FAILED = new ErrorCodeModel(41035, "历史附件修复失败，请重新预览后重试");

    /**
     * 私有读文件只能在所属业务里查看和管理。
     */
    ErrorCodeModel PRIVATE_FILE_FORBIDDEN = new ErrorCodeModel(41036, "该文件只能在所属业务里查看和管理");

    /**
     * 文件摘要要拼进对象名，只接受 32 位十六进制 MD5。
     */
    ErrorCodeModel FILE_CODE_INVALID = new ErrorCodeModel(41037, "文件摘要格式不正确");

    @Override
    void empty();
}
