package com.huake.erp.file.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ContentTypeUtils;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.file.client.PearlMinioClient;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.vo.FileTokenVo;
import com.huake.erp.model.system.entity.SysFile;
import io.minio.BucketExistsArgs;
import io.minio.CopyObjectArgs;
import io.minio.CopySource;
import io.minio.CreateMultipartUploadResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.ListObjectsArgs;
import io.minio.ListPartsResponse;
import io.minio.MakeBucketArgs;
import io.minio.ObjectWriteResponse;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.RemoveObjectsArgs;
import io.minio.Result;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.InsufficientDataException;
import io.minio.errors.InternalException;
import io.minio.errors.InvalidResponseException;
import io.minio.errors.ServerException;
import io.minio.errors.XmlParserException;
import io.minio.http.Method;
import io.minio.messages.DeleteError;
import io.minio.messages.DeleteObject;
import io.minio.messages.Item;
import io.minio.messages.Part;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * minio 工具
 *
 * @author xiaokang
 * @since 2023-01-12
 */
@Slf4j
public final class MinIoUtil {

    private static final PearlMinioClient MINIO_CLIENT = SpringUtil.getBean("minioClient");

    /**
     * 删除已确认归属的单个租户对象，直接保留存储接口的失败结果。
     */
    public static void deleteTenantObject(String key) throws Exception {
        MINIO_CLIENT.removeObject(RemoveObjectArgs.builder().bucket(FileConfig.MINIO_BUCKET_NAME).object(key).build());
    }

    /**
     * 创建一个桶
     *
     * @param bucketName 名称
     */
    public static void createBucketIfPresent(String bucketName) throws ServerException,
            InsufficientDataException,
            ErrorResponseException,
            IOException,
            NoSuchAlgorithmException,
            InvalidKeyException,
            InvalidResponseException,
            XmlParserException,
            InternalException {
        boolean found = MINIO_CLIENT.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!found) {
            MINIO_CLIENT.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }
    }

    /**
     * 上传一个文件
     *
     * @param stream     input stream
     * @param bucketName 桶
     * @param objectName 文件名
     */
    public static ObjectWriteResponse uploadFile(InputStream stream, String bucketName, String objectName)
            throws ServerException,
            InsufficientDataException, ErrorResponseException, IOException, NoSuchAlgorithmException,
            InvalidKeyException, InvalidResponseException, XmlParserException, InternalException {
        return MINIO_CLIENT.putObject(PutObjectArgs.builder().bucket(bucketName).object(objectName).contentType(ContentTypeUtils.getContentType(objectName))
                .stream(stream, -1, 10485760).build());
    }

    /**
     * 复制文件到指定目录
     *
     * @param srcObjectName  源文件全路径名称
     * @param destObjectName 目标文件全路径名称
     */
    public static String copyObject(String srcObjectName, String destObjectName)
            throws ServerException,
            InsufficientDataException, ErrorResponseException, IOException, NoSuchAlgorithmException,
            InvalidKeyException, InvalidResponseException, XmlParserException, InternalException {

        // 设置源bucket、源对象名、目标bucket和目标对象名
        String srcBucketName = FileConfig.MINIO_BUCKET_NAME;
        String destBucketName = FileConfig.MINIO_BUCKET_NAME;

        // 创建CopySource对象
        CopySource copySource = CopySource.builder()
                .bucket(srcBucketName)
                .object(srcObjectName)
                .build();

        // 构建CopyObjectArgs实例
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", ContentTypeUtils.getContentType(destObjectName));
        CopyObjectArgs copyObjectArgs = CopyObjectArgs.builder()
                .source(copySource).headers(headers)
                .bucket(destBucketName)
                .object(destObjectName).build();

        // 执行对象复制操作
        ObjectWriteResponse writeResponse = MINIO_CLIENT.copyObject(copyObjectArgs);
        log.info("Successfully copied object `" + srcObjectName + "` from bucket `" +
                srcBucketName + "` to `" + destObjectName + "` in bucket `" + destBucketName + "`");
        String prefixPath = FileConfig.MINIO_URL + StrPool.SLASH + FileConfig.MINIO_BUCKET_NAME + StrPool.SLASH;
        return prefixPath + writeResponse.object();
    }

    /**
     * 批量删除指定存储桶中的对象
     *
     * @param bucketName  存储桶名称
     * @param objectNames 对象名称列表
     */
    public static void removeObjects(String bucketName, List<String> objectNames) throws ServerException,
            InsufficientDataException, ErrorResponseException, IOException, NoSuchAlgorithmException,
            InvalidKeyException, InvalidResponseException, XmlParserException, InternalException {
        if (CollUtil.isEmpty(objectNames) || Objects.isNull(bucketName)) {
            return;
        }
        List<DeleteObject> deleteObjects = Lists.newArrayList();
        objectNames.forEach(objectName -> deleteObjects.add(new DeleteObject(objectName)));
        List<List<DeleteObject>> objectList = CollUtil.split(deleteObjects, NumberConstants.ONE_THOUSAND);
        for (List<DeleteObject> objects : objectList) {
            Iterable<Result<DeleteError>> results = MINIO_CLIENT.removeObjects(RemoveObjectsArgs.builder().bucket(bucketName).objects(objects).build());
            for (Result<DeleteError> result : results) {
                // minio删除对象后 一定要遍历 否则删除失败；返回的每一项都是没删掉的对象
                DeleteError error = result.get();
                throw new IllegalStateException("MinIO 删除失败：" + error.objectName() + " " + error.message());
            }
        }
    }

    /**
     * 批量删除指定目录下的文件
     *
     * @param prefixKeys     指定目录
     * @param modifiedBefore 只删最后修改时间早于它的对象；为空时清空目录
     */
    public static void removeObjectsByPrefix(List<String> prefixKeys, Date modifiedBefore) {
        if (CollUtil.isEmpty(prefixKeys)) {
            return;
        }
        String bucketName = FileConfig.MINIO_BUCKET_NAME;
        try {
            for (String prefixKey : prefixKeys) {
                // 获取指定前缀下的所有对象
                Iterable<Result<Item>> myObjects = MINIO_CLIENT.listObjects(ListObjectsArgs.builder().bucket(bucketName).prefix(prefixKey).recursive(true).build());
                // 遍历并删除每个对象
                List<DeleteObject> deleteObjects = Lists.newArrayList();
                for (Result<Item> item : myObjects) {
                    Item i = item.get();
                    if (modifiedBefore != null && !i.lastModified().toInstant().isBefore(modifiedBefore.toInstant())) {
                        continue;
                    }
                    log.info("Deleting prefixKey:{} object: {}", prefixKey, i.objectName());
                    deleteObjects.add(new DeleteObject(i.objectName()));
                }
                if (CollUtil.isEmpty(deleteObjects)) {
                    continue;
                }
                List<List<DeleteObject>> objectList = CollUtil.split(deleteObjects, NumberConstants.ONE_THOUSAND);
                for (List<DeleteObject> objects : objectList) {
                    Iterable<Result<DeleteError>> results = MINIO_CLIENT.removeObjects(RemoveObjectsArgs.builder().bucket(bucketName).objects(objects).build());
                    for (Result<DeleteError> result : results) {
                        // minio删除对象后 一定要遍历 否则删除失败；返回的每一项都是没删掉的对象
                        DeleteError error = result.get();
                        throw new IllegalStateException("MinIO 删除失败：" + error.objectName() + " " + error.message());
                    }
                }
            }
        } catch (Exception e) {
            // 抛给定时任务，让调度记失败、重试
            throw new ServiceException(FileErrorCode.FILE_DELETE_FAILED, e);
        }
    }


    /**
     * 判断文件是否存在
     *
     * @param objectName 文件名
     */
    public static boolean objectIsExists(String objectName) {
        String bucket = FileConfig.MINIO_BUCKET_NAME;
        boolean exist = false;
        try {
            MINIO_CLIENT.statObject(StatObjectArgs.builder().bucket(bucket).object(objectName).build());
            exist = true;
        } catch (Exception e) {
            log.error("判断文件存在异常,bucket:{},objectName:{}", bucket, objectName, e);
        }
        return exist;
    }

    private MinIoUtil() {
    }


    /**
     * miniIO获取临时访问凭证
     *
     * @param durationSeconds 超时时间
     * @param objectName      对象名称
     * @return #{@link FileTokenVo}
     */
    public static FileTokenVo getMiniSessionToken(Long durationSeconds, String objectName, Integer objType, Map<String, String> reqParams, Long tenantId, Long orgId) {
        try {
            String bucket = FileConfig.MINIO_BUCKET_NAME;
            String ossFinalPath = FileUploadUtils.getOssFinalPath(tenantId, orgId, objType);
            //增加文件存储路径
            objectName = ossFinalPath + StrPool.SLASH + objectName;
            String product = MINIO_CLIENT.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.PUT) //这里必须是PUT，如果是GET的话就是文件访问地址了。如果是POST上传会报错.
                            .bucket(bucket)
                            .object(objectName)
                            .expiry(Math.toIntExact(durationSeconds))
                            .extraQueryParams(reqParams)
                            .build());
            FileTokenVo vo = new FileTokenVo();
            vo.setStsToken(product);
            vo.setBucket(bucket);
            vo.setUploadDirectory(ossFinalPath);
            return vo;
        } catch (Exception e) {
            log.error("getMiniSessionToken error message is: {}", e.getMessage());
            throw new ServiceException(FileErrorCode.MINIO_CONFIGURATION_IS_INCORRECT);
        }
    }

    /**
     * 上传分片上传请求，返回uploadId
     */
    public static CreateMultipartUploadResponse uploadId(String region, String objectName, Multimap<String, String> headers, Multimap<String, String> extraQueryParams,
                                                         Integer objType, Long tenantId, Long orgId)
            throws NoSuchAlgorithmException, InsufficientDataException, IOException, InvalidKeyException, ServerException,
            XmlParserException, ErrorResponseException, InternalException, InvalidResponseException {
        String bucketName = FileConfig.MINIO_BUCKET_NAME;
        //增加文件存储路径
        String ossFinalPath = FileUploadUtils.getOssFinalPath(tenantId, orgId, objType);
        objectName = ossFinalPath + StrPool.SLASH + objectName;
        return MINIO_CLIENT.createMultipartUpload(bucketName, region, objectName, headers, extraQueryParams);
    }

    /**
     * 完成分片上传，执行合并文件
     *
     * @param region           区域
     * @param objectName       对象名
     * @param uploadId         上传ID
     * @param parts            分片
     * @param extraHeaders     额外消息头
     * @param extraQueryParams 额外查询参数
     */
    public static ObjectWriteResponse completeMultipartUpload(String region, String objectName, String uploadId, Part[] parts,
                                                              Multimap<String, String> extraHeaders, Multimap<String, String> extraQueryParams)
            throws NoSuchAlgorithmException, InsufficientDataException, IOException, InvalidKeyException, ServerException,
            XmlParserException, ErrorResponseException, InternalException, InvalidResponseException {
        String bucketName = FileConfig.MINIO_BUCKET_NAME;
        return MINIO_CLIENT.completeMultipartUpload(bucketName, region, objectName, uploadId, parts, extraHeaders, extraQueryParams);
    }

    /**
     * 查询分片数据
     *
     * @param region     区域
     * @param objectName 对象名
     * @param uploadId   上传ID
     */
    public static ListPartsResponse listMultipart(String region, String objectName, Integer maxParts, Integer partNumberMarker, String uploadId)
            throws NoSuchAlgorithmException, InsufficientDataException, IOException, InvalidKeyException, ServerException,
            XmlParserException, ErrorResponseException, InternalException, InvalidResponseException {
        String bucketName = FileConfig.MINIO_BUCKET_NAME;
        return MINIO_CLIENT.listMultipart(bucketName, region, objectName, maxParts, partNumberMarker, uploadId);
    }

    /**
     * 本地服务器文件批量上传
     *
     * @param files   上传的文件
     * @param objType 业务类型
     * @return 返回上传成功的文件名|文件路径|文件
     */
    public static List<SysFile> doUploadMinio(MultipartFile[] files, Integer objType, Long tenantId, Long orgId) {
        // 拼接本地最终上传目录
        List<SysFile> result = Lists.newArrayList();
        String prefixPath = FileConfig.MINIO_URL + StrPool.SLASH + FileConfig.MINIO_BUCKET_NAME + StrPool.SLASH;
        for (MultipartFile file : files) {
            try (InputStream inputStream = file.getInputStream()) {
                String originalFilename = file.getOriginalFilename();
                String formatFileName = FileNameFormatUtil.formatFileName(originalFilename);
                String fileExt = FileUtil.getSuffix(formatFileName);

                // 文件唯一标识码 判断文件是否存在于文件存储服务器 如果文件上传过 则本次忽略上传
                String md5Hex = DigestUtil.md5Hex(inputStream);
                // 文件id
                long fileKey = IdWorker.getId();
                String ossFinalPath = FileUploadUtils.getOssFinalPath(tenantId, orgId, objType);
                ossFinalPath = ossFinalPath + md5Hex + StrPool.DOT + fileExt;
                doUploadWithMinio(file, FileConfig.MINIO_BUCKET_NAME, ossFinalPath);
                SysFile sysFile = new SysFile();
                sysFile.setFileId(fileKey);
                sysFile.setFileStoragePath(ossFinalPath);
                sysFile.setFilePath(prefixPath + ossFinalPath);
                sysFile.setFileRealName(formatFileName);
                sysFile.setFileExt(fileExt);
                sysFile.setFileSize(FileUtil.readableFileSize(file.getSize()));
                sysFile.setFileBytes(FileByteSizeConvert.parse(sysFile.getFileSize()));
                sysFile.setMd5Code(md5Hex);
                result.add(sysFile);
            } catch (Exception e) {
                log.error("MinIoUtil.upload error", e);
                String msg = "The request signature we calculated does not match the signature you provided. Check your key and signing method.";
                if (CharSequenceUtil.isNotBlank(e.getMessage()) && e.getMessage().contains(msg)) {
                    throw new ServiceException(FileErrorCode.FILE_UPLOAD_FAILED_CHECK_MINIO_CONFIGURATION);
                }
                throw new ServiceException(FileErrorCode.FILE_UPLOAD_FAILED);
            }
        }
        return result;
    }


    /**
     * minio上传
     *
     * @param file         上传文集那柳
     * @param bucketName   上传目标桶名
     * @param ossFinalPath 上传目标路径
     */
    private static void doUploadWithMinio(MultipartFile file, String bucketName, String ossFinalPath) {
        try (InputStream inputStream = file.getInputStream()) {
            MinIoUtil.uploadFile(inputStream, bucketName, ossFinalPath);
        } catch (Exception e) {
            log.error("minio upload failed file = {} ossFinalPath = {}", file.getOriginalFilename(), ossFinalPath, e);
        }
    }


    /**
     * minio拷贝文件到指定目录
     *
     * @param sysFile    源文件
     * @param targetPath 目标路径
     * @return 拷贝后文件访问路径
     */
    public static String copyObject(SysFile sysFile, String targetPath) {
        try {
            return copyObject(sysFile.getFileStoragePath(), targetPath);
        } catch (Exception e) {
            log.error("minio copyObject failed targetPath = {}", targetPath, e);
        }
        return null;
    }

}


