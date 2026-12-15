package com.huake.erp.file.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.InvalidExtensionException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.commons.CommonsMultipartFile;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 文件上传工具类
 *
 * @author xiaokang
 * @since 2022-12-28
 */
@Slf4j
public final class FileUploadUtils {


    /**
     * 根据文件路径上传
     *
     * @param files   上传的文件
     * @param objType 业务类型
     * @return 文件名称
     */
    public static List<SysFile> upload(MultipartFile[] files, Integer objType, List<SysFile> uploadedFile, Long tenantId, Long orgId) {
        try {
            String fileType = FileConfig.FILE_TYPE;
            if (FileConstant.FILE_MINIO.equalsIgnoreCase(fileType)) {
                return MinIoUtil.doUploadMinio(files, objType, tenantId, orgId);
            } else if (FileConstant.FILE_OSS.equalsIgnoreCase(fileType)) {
                return OssUtil.putObject(files, objType, tenantId, orgId, uploadedFile);
            }
        } finally {
            // 删除临时文件
            for (MultipartFile file : files) {
                if (Objects.nonNull(file) && file instanceof CommonsMultipartFile commonsMultipartFile) {
                    commonsMultipartFile.getFileItem().delete();
                }
            }
        }
        throw new ServiceException(FileErrorCode.FILE_TYPE_UNKNOWN);
    }


    /**
     * 文件拷贝
     *
     * @param sysFile 源文件
     * @return 复制后的地址
     */
    public static String copyFile(SysFile sysFile) {
        String targetPath = getTargetPath(sysFile);
        String fileType = FileConfig.FILE_TYPE;
        if (FileConstant.FILE_MINIO.equalsIgnoreCase(fileType)) {
            return MinIoUtil.copyObject(sysFile, FileConstant.FILE_UPLOAD_TMP + targetPath);
        } else if (FileConstant.FILE_OSS.equalsIgnoreCase(fileType)) {
            return OssUtil.copyObject(sysFile.getFileStoragePath(), FileConstant.FILE_UPLOAD_TMP + targetPath);
        }
        throw new ServiceException(FileErrorCode.FILE_TYPE_UNKNOWN);
    }

    private static String getTargetPath(SysFile sysFile) {
        String md5Code = sysFile.getMd5Code();
        // File.separatorChar instead of '/'
        return md5Code + StrPool.SLASH + sysFile.getFileRealName();
    }


    /**
     * 批量删除指定目录下的文件
     *
     * @param prefixKeys     指定目录
     * @param modifiedBefore 只删最后修改时间早于它的对象；为空时清空目录
     */
    public static void deleteByPrefix(List<String> prefixKeys, Date modifiedBefore) {
        if (CollUtil.isEmpty(prefixKeys)) {
            return;
        }
        String fileType = FileConfig.FILE_TYPE;
        if (FileConstant.FILE_MINIO.equalsIgnoreCase(fileType)) {
            MinIoUtil.removeObjectsByPrefix(prefixKeys, modifiedBefore);
        } else if (FileConstant.FILE_OSS.equalsIgnoreCase(fileType)) {
            OssUtil.deleteObjectsByPrefix(prefixKeys, modifiedBefore);
        } else {
            throw new ServiceException(FileErrorCode.FILE_TYPE_UNKNOWN);
        }
    }

    /**
     * 获得OSS访问前缀
     *
     * @return internalUrl 内网访问地址
     */
    public static String loadExternalNet() {
        String externalNet = "";
        if (FileConstant.FILE_MINIO.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            externalNet = FileConfig.MINIO_URL;
            String bucketName = FileConfig.MINIO_BUCKET_NAME;
            externalNet = externalNet + "/" + bucketName;
        } else if (FileConstant.FILE_OSS.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            externalNet = FileConfig.OSS_EXTERNAL_NET;
        }
        return externalNet;
    }


    /**
     * 根据文件路径上传
     *
     * @param filePath 内网地址
     * @return 文件名称
     */
    public static InputStream loadInputSteamByFilePath(String filePath) throws Exception {
        if (FileConstant.FILE_OSS.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            return OssUtil.loadOssInputSteams(filePath);
        }
        return null;
    }


    /**
     * 组装本地上传最终路径 [指定配置根目录/租户id/组织id/业务目录]
     *
     * @param objType 业务目录类型
     * @return path
     */
    public static String getOssFinalPath(Long tenantId, Long orgId, Integer objType) {
        if (Objects.isNull(tenantId) && Objects.equals(FileObjTypeEnum.PRINT_TEMPLATE.getObjType(), objType)) {
            // 打印下载生成文件拿不到模板租户时，放入临时预览目录，避免进入 null/print 目录。
            return FileConstant.FILE_UPLOAD_TMP;
        }
        StringBuilder rootPath = new StringBuilder(String.valueOf(tenantId)).append(StrPool.SLASH);

        if (ObjectUtil.isNotEmpty(orgId)) {
            rootPath.append(orgId).append(StrPool.SLASH);
        }
        String targetDirectory = "";
        if (FileObjTypeEnum.containKey(objType)) {
            targetDirectory = FileObjTypeEnum.parseValue(objType).getObjDir();
        }
        if (CharSequenceUtil.isNotBlank(targetDirectory)) {
            rootPath.append(targetDirectory).append(StrPool.SLASH);
        }
        return rootPath.toString();
    }

    /**
     * 判断文件是否存在
     *
     * @param file 附件信息
     * @return 是否存在
     */
    public static Boolean fileExists(SysFile file) {
        // 当前配置文件类型和文件类型不一致 直接返回false
        if (!FileConfig.FILE_TYPE.equalsIgnoreCase(file.getFileSourceType())) {
            return false;
        }
        if (FileConstant.FILE_OSS.equalsIgnoreCase(file.getFileSourceType())) {
            return OssUtil.exist(file.getFileStoragePath());
        } else if (FileConstant.FILE_MINIO.equalsIgnoreCase(file.getFileSourceType())) {
            return MinIoUtil.objectIsExists(file.getFileStoragePath());
        }
        return false;
    }


    /**
     * 文件大小校验
     *
     * @param file 上传的文件
     */
    public static void assertAllowed(MultipartFile file, String[] allowedExtension) throws ServiceException {
        if (null == file) {
            throw new ServiceException(FileErrorCode.FILE_EMPTY);
        }
        String originalFilename = file.getOriginalFilename();
        int fileNameLength = CharSequenceUtil.byteLength(originalFilename, StandardCharsets.UTF_8);
        // 文件有效性校验
        if (fileNameLength == 0 || file.getContentType() == null && file.getSize() == NumberConstants.INTEGER_ZERO) {
            throw new ServiceException(FileErrorCode.FILE_EMPTY);
        }
        if (fileNameLength > FileConstant.DEFAULT_FILE_NAME_LENGTH) {
            log.error("fileName = {}, fileNameLength == {}", originalFilename, fileNameLength);
            throw new ServiceException(FileErrorCode.FILE_NAME_TOO_LONG);
        }
        long size = file.getSize();
        if (size > FileConfig.DEFAULT_FILE_SIZE) {
            throw new ServiceException(FileErrorCode.FILE_SIZE_TOO_LARGE);
        }

        String extension = FileUtil.getSuffix(originalFilename);
        if (allowedExtension != null && !isAllowedExtension(extension, allowedExtension)) {
            throw new InvalidExtensionException(allowedExtension, extension, originalFilename);
        }
    }

    /**
     * 判断MIME类型是否是允许的MIME类型
     *
     * @param extension        上传文件类型
     * @param allowedExtension 允许上传文件类型
     * @return true/false
     */
    public static boolean isAllowedExtension(String extension, String[] allowedExtension) {
        if (CharSequenceUtil.isBlank(extension)) {
            return true;
        }
        for (String str : allowedExtension) {
            if (str.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 删除文件
     *
     * @param filePath 文件存储路径
     */
    public static void deleteFile(String filePath) {
        File file = new File(filePath);
        FileUtil.del(file);
    }

    /**
     * 删除文件
     *
     * @param filePaths 文件存储路径
     */
    public static void deleteFiles(List<String> filePaths) {
        if (CollUtil.isEmpty(filePaths)) {
            return;
        }
        filePaths.forEach(FileUploadUtils::deleteFile);
    }

    private FileUploadUtils() {
    }


}
