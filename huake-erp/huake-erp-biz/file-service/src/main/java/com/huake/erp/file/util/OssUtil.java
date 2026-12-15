package com.huake.erp.file.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;
import com.aliyun.oss.ClientException;
import com.aliyun.oss.HttpMethod;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSErrorCode;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.internal.OSSHeaders;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.PartETag;
import com.aliyun.oss.model.UploadPartCopyRequest;
import com.aliyun.oss.model.InitiateMultipartUploadRequest;
import com.aliyun.oss.model.CompleteMultipartUploadRequest;
import com.aliyun.oss.model.AbortMultipartUploadRequest;
import com.aliyun.oss.model.CopyObjectRequest;
import com.aliyun.oss.model.CopyObjectResult;
import com.aliyun.oss.model.CreateBucketRequest;
import com.aliyun.oss.model.DataRedundancyType;
import com.aliyun.oss.model.DeleteObjectsRequest;
import com.aliyun.oss.model.HnsStatus;
import com.aliyun.oss.model.ListObjectsRequest;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.OSSObject;
import com.aliyun.oss.model.OSSObjectSummary;
import com.aliyun.oss.model.ObjectListing;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyun.oss.model.ObjectPermission;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.StorageClass;
import com.aliyuncs.DefaultAcsClient;
import com.aliyuncs.auth.sts.AssumeRoleRequest;
import com.aliyuncs.auth.sts.AssumeRoleResponse;
import com.aliyuncs.http.MethodType;
import com.aliyuncs.profile.DefaultProfile;
import com.aliyuncs.profile.IClientProfile;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ContentTypeUtils;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.vo.FileTokenVo;
import com.huake.erp.model.system.entity.SysFile;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author xiaokang
 * @since 2023-01-12
 */
@Slf4j
public final class OssUtil {

    private static final Integer BATCH_DEL_SIZE = 1000;

    /**
     * 删除已确认归属的单个租户对象，失败交由清理任务处理。
     */
    public static void deleteTenantObject(String key) {
        getInternalClient().deleteObject(FileConfig.OSS_DEFAULT_BUCKET_NAME, key);
    }

    /**
     * 共享的 OSS 客户端实例
     */
    private static volatile OSS oss;

    /**
     * 共享的 OSS 客户端实例
     */
    private static volatile OSS ossInternalClient;

    /**
     * 获取OSS 客户端
     *
     * @return client
     */
    private static OSS getOss() {
        if (oss == null) {
            synchronized (OssUtil.class) {
                if (oss == null) {
                    oss = new OSSClientBuilder()
                            .build(FileConfig.OSS_ENDPOINT, FileConfig.OSS_ACCESS_KEY_ID, FileConfig.OSS_ACCESS_KEY_SECRET);
                }
            }
        }
        return oss;
    }

    /**
     * 获取OSS 客户端
     *
     * @return client
     */
    private static OSS getInternalClient() {
        if (ossInternalClient == null) {
            synchronized (OssUtil.class) {
                if (ossInternalClient == null) {
                    ossInternalClient = new OSSClientBuilder()
                            .build(FileConfig.OSS_INTERNAL, FileConfig.OSS_ACCESS_KEY_ID, FileConfig.OSS_ACCESS_KEY_SECRET);
                }
            }
        }
        return ossInternalClient;
    }


    /**
     * 创建bucket
     *
     * @param bucketName oss桶名称
     */
    public static void createBucked(String bucketName) {
        OSS client = getOss();
        try {
            // 创建CreateBucketRequest对象。
            CreateBucketRequest createBucketRequest = new CreateBucketRequest(bucketName).withHnsStatus(HnsStatus.Enabled);

            // 此处以设置存储空间的存储类型为标准存储为例介绍。
            createBucketRequest.setStorageClass(StorageClass.Standard);
            // 数据容灾类型默认为本地冗余存储，即DataRedundancyType.LRS。
            // 如果需要设置数据容灾类型为同城冗余存储，请设置为DataRedundancyType.ZRS。
            createBucketRequest.setDataRedundancyType(DataRedundancyType.ZRS);
            // 设置存储空间的权限为公共读，默认为私有。
            createBucketRequest.setCannedACL(CannedAccessControlList.PublicRead);
            // 创建存储空间。
            client.createBucket(createBucketRequest);
        } catch (OSSException oe) {
            log.error("createBucked Error Message:" + oe.getErrorMessage());
            log.error("Error Code:" + oe.getErrorCode());
            log.error("Request ID:" + oe.getRequestId());
            log.error("Host ID:" + oe.getHostId());
        } catch (ClientException ce) {
            log.error("Error Message: {}", ce.getMessage());
        }
    }

    /**
     * 使用RAM用户扮演RAM角色获取临时访问凭证
     *
     * @param objType  文件类型
     * @param tenantId 租户id
     * @param orgId    组织id
     * @return 临时访问凭证
     */
    public static FileTokenVo getOssSessionToken(Integer objType, Long tenantId, Long orgId, Boolean forceFresh) {
        String policy = FileConfig.OSS_POLICY;
        String requestID = "";
        try {
            String stsRedisKey = FileConstant.UPLOAD_STS_PREFIX + FileConstant.FILE_OSS;
            FileTokenVo tokenVo;
            if (Boolean.TRUE.equals(forceFresh)) {
                tokenVo = doGetFileTokenVo(tenantId, orgId, objType, policy, stsRedisKey);
            } else {
                String stsToken = RedisUtil.strGet(stsRedisKey);
                if (Objects.isNull(stsToken)) {
                    tokenVo = doGetFileTokenVo(tenantId, orgId, objType, policy, stsRedisKey);
                } else {
                    tokenVo = JSONUtil.toBean(stsToken, FileTokenVo.class);
                }
            }
            return tokenVo;
        } catch (com.aliyuncs.exceptions.ClientException e) {
            log.error("getSTS Error Message: RequestID=" + requestID + "\n" + e.getMessage());
            throw new ServiceException(FileErrorCode.OSS_CONFIGURATION_IS_INCORRECT);
        }
    }

    /**
     * 只能上传指定一个对象的临时凭证（浏览器分片直传大文件用，如 AI 云记导入的音视频）。
     *
     * <p>不复用全局上传凭证：策略只放行这一个对象的写入和分片操作，不能读、不能列目录、不能写其他路径；
     * 每次单独申请，不进 Redis 缓存，也不打印密钥。</p>
     *
     * @param objectKey       对象 key
     * @param durationSeconds 有效期（秒，900～3600）
     * @return 临时凭证（uploadDirectory 为对象 key）
     */
    public static FileTokenVo getObjectUploadToken(String objectKey, long durationSeconds) {
        String resource = "acs:oss:*:*:" + FileConfig.OSS_DEFAULT_BUCKET_NAME + "/" + objectKey;
        String policy = "{\"Version\":\"1\",\"Statement\":[{\"Effect\":\"Allow\",\"Action\":["
                + "\"oss:PutObject\",\"oss:InitiateMultipartUpload\",\"oss:UploadPart\",\"oss:CompleteMultipartUpload\","
                + "\"oss:AbortMultipartUpload\",\"oss:ListParts\"],\"Resource\":[\"" + resource + "\"]}]}";
        try {
            DefaultProfile.addEndpoint(FileConfig.OSS_REGION, "Sts", FileConfig.OSS_STS_ENDPOINT);
            IClientProfile profile = DefaultProfile.getProfile(FileConfig.OSS_REGION, FileConfig.OSS_ACCESS_KEY_ID,
                    FileConfig.OSS_ACCESS_KEY_SECRET);
            DefaultAcsClient client = new DefaultAcsClient(profile);
            AssumeRoleRequest request = new AssumeRoleRequest();
            request.setSysMethod(MethodType.POST);
            request.setRoleArn(FileConfig.OSS_ROLE_ARN);
            request.setRoleSessionName(FileConfig.OSS_ROLE_SESSION_NAME);
            request.setPolicy(policy);
            request.setDurationSeconds(Math.max(900L, Math.min(3600L, durationSeconds)));
            AssumeRoleResponse response = client.getAcsResponse(request);
            FileTokenVo tokenVo = new FileTokenVo();
            tokenVo.setAccessKeyId(response.getCredentials().getAccessKeyId());
            tokenVo.setAccessKeySecret(response.getCredentials().getAccessKeySecret());
            tokenVo.setStsToken(response.getCredentials().getSecurityToken());
            tokenVo.setBucket(FileConfig.OSS_DEFAULT_BUCKET_NAME);
            tokenVo.setRegion(FileConfig.OSS_REGION);
            tokenVo.setUploadDirectory(objectKey);
            log.info("issued object upload sts, key={}, expiration={}", objectKey, response.getCredentials().getExpiration());
            return tokenVo;
        } catch (com.aliyuncs.exceptions.ClientException e) {
            log.error("get object upload sts failed: {}", e.getMessage());
            throw new ServiceException(FileErrorCode.OSS_CONFIGURATION_IS_INCORRECT);
        }
    }

    /**
     * 对象大小（字节），对象不存在时返回 -1；网络、权限等其他错误照常抛出，由调用方重试或报错。
     *
     * @param key 对象 key
     * @return 字节数
     */
    public static long objectSize(String key) {
        try {
            return getOss().getObjectMetadata(FileConfig.OSS_DEFAULT_BUCKET_NAME, key).getContentLength();
        } catch (OSSException e) {
            if (OSSErrorCode.NO_SUCH_KEY.equals(e.getErrorCode())) {
                return -1L;
            }
            throw e;
        }
    }

    /**
     * 对象的 ACL 是否私有（显式私有；继承桶权限的不算，桶是公共读）。
     *
     * @param key 对象 key
     * @return 是否
     */
    public static boolean isPrivate(String key) {
        return getOss().getObjectAcl(FileConfig.OSS_DEFAULT_BUCKET_NAME, key).getPermission() == ObjectPermission.Private;
    }

    /**
     * 上传一个私有读对象（录音这类不能公开的文件）。
     *
     * @param input       内容
     * @param key         对象 key
     * @param contentType 类型
     */
    public static void uploadPrivate(InputStream input, String key, String contentType) {
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentType(contentType);
        meta.setObjectAcl(CannedAccessControlList.Private);
        getOss().putObject(new PutObjectRequest(FileConfig.OSS_DEFAULT_BUCKET_NAME, key, input, meta));
    }

    /**
     * 私有对象的限时访问地址（公网 https，可给浏览器播放，也可交给外部服务读取）。
     *
     * @param key     对象 key
     * @param seconds 有效期（秒）
     * @return 带签名的地址
     */
    public static String privateUrl(String key, long seconds) {
        Date expiration = new Date(System.currentTimeMillis() + seconds * 1000L);
        String url = getOss().generatePresignedUrl(FileConfig.OSS_DEFAULT_BUCKET_NAME, key, expiration, HttpMethod.GET)
                .toString();
        return url.startsWith("http://") ? "https://" + url.substring("http://".length()) : url;
    }

    /**
     * 读对象开头的若干字节（看文件头判断真实格式用）。
     *
     * @param key   对象 key
     * @param bytes 最多读多少字节
     * @return 内容（对象比它短就返回全部）
     * @throws IOException 读取失败
     */
    public static byte[] readHead(String key, int bytes) throws IOException {
        GetObjectRequest request = new GetObjectRequest(FileConfig.OSS_DEFAULT_BUCKET_NAME, key);
        request.setRange(0, bytes - 1L);
        try (OSSObject object = getInternalClient().getObject(request); InputStream input = object.getObjectContent()) {
            return input.readNBytes(bytes);
        }
    }

    /**
     * 把对象流式下载到本地文件（不整块进内存）。
     *
     * @param key    对象 key
     * @param target 本地文件
     * @throws IOException 读写失败
     */
    public static void downloadTo(String key, Path target) throws IOException {
        try (OSSObject object = getInternalClient().getObject(FileConfig.OSS_DEFAULT_BUCKET_NAME, key);
             InputStream input = object.getObjectContent()) {
            Files.copy(input, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    @NotNull
    private static FileTokenVo doGetFileTokenVo(Long tenantId, Long orgId, Integer objType, String policy, String stsKey) throws com.aliyuncs.exceptions.ClientException {
        String stsToken;
        FileTokenVo tokenVo;
        // regionId表示RAM的地域ID。以华东1（杭州）地域为例，regionID填写为cn-hangzhou。也可以保留默认值，默认值为空字符串（""）。
        String regionId = FileConfig.OSS_REGION;
        // 添加endpoint。适用于Java SDK 3.12.0及以上版本。
        DefaultProfile.addEndpoint(regionId, "Sts", FileConfig.OSS_STS_ENDPOINT);
        // 构造default profile。
        IClientProfile profile = DefaultProfile.getProfile(regionId, FileConfig.OSS_ACCESS_KEY_ID, FileConfig.OSS_ACCESS_KEY_SECRET);
        // 构造client。
        DefaultAcsClient client = new DefaultAcsClient(profile);
        final AssumeRoleRequest request = new AssumeRoleRequest();
        // 适用于Java SDK 3.12.0及以上版本。
        request.setSysMethod(MethodType.POST);
        request.setRoleArn(FileConfig.OSS_ROLE_ARN);
        request.setRoleSessionName(FileConfig.OSS_ROLE_SESSION_NAME);
        request.setPolicy(policy);
        request.setDurationSeconds(3600L);
        AssumeRoleResponse response = client.getAcsResponse(request);
        tokenVo = new FileTokenVo();
        tokenVo.setAccessKeyId(response.getCredentials().getAccessKeyId());
        tokenVo.setAccessKeySecret(response.getCredentials().getAccessKeySecret());
        tokenVo.setStsToken(response.getCredentials().getSecurityToken());
        tokenVo.setBucket(FileConfig.OSS_DEFAULT_BUCKET_NAME);
        tokenVo.setRegion(FileConfig.OSS_REGION);
        stsToken = JSONUtil.toJsonStr(tokenVo);
        RedisUtil.strSet(stsKey, stsToken, 1800L);
        // 只记到期时间和请求号，临时密钥不进日志
        log.info("oss getSTS expiration={}, requestId={}", response.getCredentials().getExpiration(), response.getRequestId());
        return tokenVo;
    }


    /**
     * 生成签名URL
     *
     * @param sysFile 图片信息
     * @return 文件地址
     */
    public static String signatureUrl(SysFile sysFile) {
        try {
            OSS client = getInternalClient();

            Date now = new Date();
            Date endTime = DateUtil.offsetMinute(now, 5);
            URL url = client.generatePresignedUrl(FileConfig.OSS_DEFAULT_BUCKET_NAME, sysFile.getFileStoragePath(), endTime, HttpMethod.GET);
            return url.toString();
        } catch (OSSException oe) {
            log.error("signatureUrl Error Message: " + oe.getErrorCode());
            log.error("signatureUrl Error Code:       " + oe.getErrorCode());
            log.error("signatureUrl Request ID:      " + oe.getRequestId());
            log.error("signatureUrl Host ID:           " + oe.getHostId());
            throw oe;
        } catch (ClientException ce) {
            log.error("signatureUrl Error Message: " + ce.getMessage());
            throw ce;
        }
    }


    /**
     * 批量删除文件
     *
     * @param keys 文件key
     */
    public static void deleteObjects(List<String> keys) {
        if (CollUtil.isEmpty(keys)) {
            return;
        }
        OSS client = getOss();
        String bucketName = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        // oss批量删除单次上限为1000 此处需要分批删除
        // 参考 https://help.aliyun.com/zh/oss/developer-reference/deletemultipleobjects
        // 异常 Key 使用无 XML 请求体和响应体的单文件删除，保留原始 Key。
        List<String> safeKeys = new ArrayList<>();
        for (String key : keys) {
            if (FileStorageNameUtil.hasInvalidXmlCharacter(key)) {
                client.deleteObject(bucketName, key);
            } else {
                safeKeys.add(key);
            }
        }
        List<List<String>> keyList = CollUtil.split(safeKeys, NumberConstants.ONE_THOUSAND);
        for (List<String> key : keyList) {
            DeleteObjectsRequest deleteObjectsRequest = new DeleteObjectsRequest(bucketName);
            deleteObjectsRequest.setKeys(key);
            // 详细模式只列出删成功的（对象本就不存在也算成功），少了的就是没删掉
            Set<String> failed = new HashSet<>(key);
            client.deleteObjects(deleteObjectsRequest).getDeletedObjects().forEach(failed::remove);
            if (!failed.isEmpty()) {
                log.error("OSS 批量删除有 {} 个对象没删掉：{}", failed.size(), failed);
                throw new ServiceException(FileErrorCode.FILE_DELETE_FAILED);
            }
        }
    }


    /**
     * 批量删除多个前缀目录下的文件
     *
     * @param prefixes       目录前缀集合（例如 ["src/","backup/"],不要以 / 开头）
     * @param modifiedBefore 只删最后修改时间早于它的对象；为空时清空目录
     * @throws OSSException 列举或删除失败（抛给定时任务，让调度记失败、重试）
     */
    public static void deleteObjectsByPrefix(List<String> prefixes, Date modifiedBefore) {
        OSS clinet = getOss();
        String bucketName = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        for (String prefix : prefixes) {
            log.info("开始删除前缀 [{}] 下的文件...", prefix);
            String nextMarker = null;
            ObjectListing objectListing;
            do {
                ListObjectsRequest listObjectsRequest = new ListObjectsRequest(bucketName)
                        .withPrefix(prefix)
                        .withMarker(nextMarker)
                        .withMaxKeys(BATCH_DEL_SIZE);

                objectListing = clinet.listObjects(listObjectsRequest);
                List<OSSObjectSummary> summaries = objectListing.getObjectSummaries();

                List<String> keys = new ArrayList<>();
                for (OSSObjectSummary s : summaries) {
                    if (modifiedBefore == null || s.getLastModified().before(modifiedBefore)) {
                        keys.add(s.getKey());
                        log.info("准备删除: {}", s.getKey());
                    }
                }
                if (!keys.isEmpty()) {
                    // 与定时清理共用删除入口，异常 Key 不进入 XML 批量报文。
                    deleteObjects(keys);
                }
                nextMarker = objectListing.getNextMarker();
            } while (objectListing.isTruncated());
            log.info("前缀 [{}] 删除完成", prefix);
        }
    }


    /**
     * 上传文件流到阿里云OSS
     *
     * @param files 要上传的文件
     * @return 文件地址
     */
    @SneakyThrows
    public static List<SysFile> putObject(MultipartFile[] files, Integer objType, Long tenantId, Long orgId, List<SysFile> uploadedFile) {
        List<SysFile> sysFiles = Lists.newArrayList();
        OSS client = getOss();
        String bucketName = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        String ossFinalPath = FileUploadUtils.getOssFinalPath(tenantId, orgId, objType);
        Map<String, SysFile> md5CodeMap = uploadedFile.stream()
                .filter(file -> !FileStorageNameUtil.isAbnormal(file.getFileStoragePath()))
                .collect(Collectors.toMap(
                        SysFile::getMd5Code,
                        sysFile -> sysFile,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));
        try {
            for (MultipartFile file : files) {
                try (InputStream fileInputStream = file.getInputStream()) {
                    long fileKey = IdWorker.getId();
                    String originalFilename = FileNameFormatUtil.formatFileName(file.getOriginalFilename());
                    String md5Code;
                    try (InputStream inputStream = file.getInputStream()) {
                        md5Code = DigestUtil.md5Hex(inputStream);
                    }
                    if (!md5CodeMap.containsKey(md5Code)) {
                        //文件命名以文件流的MD5名称作为文件名,防止OSS重复问题
                        String fileType = FilenameUtils.getExtension(originalFilename);
                        String fileFinalName = ossFinalPath + md5Code + "." + fileType;
                        // 设置元对象属性
                        ObjectMetadata metadata = new ObjectMetadata();
                        metadata.setContentType(ContentTypeUtils.getContentType(fileFinalName));
                        // 创建PutObjectRequest对象。
                        PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, fileFinalName, fileInputStream, metadata);
                        // 创建PutObject请求。
                        client.putObject(putObjectRequest);
                        try (InputStream input = file.getInputStream()) {
                            sysFiles.add(createSysFile(input, md5Code, fileFinalName, originalFilename, fileKey));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("OSS.upload error", e);
            throw new ServiceException(FileErrorCode.FILE_UPLOAD_FAILED);
        }
        return sysFiles;
    }


    /** 按 ETag 复制同一版本，分片复制兼容超过单次 CopyObject 限制的视频。 */
    public static void copyPrivate(String source, String target, String contentType, long size) {
        OSS client = getInternalClient();
        String bucket = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        ObjectMetadata sourceMeta = client.getObjectMetadata(bucket, source);
        if (sourceMeta.getContentLength() != size) {
            throw new ServiceException(FileErrorCode.OSS_FILE_REPLICATION_EXCEPTION);
        }
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentType(contentType);
        meta.setObjectAcl(CannedAccessControlList.Private);
        String upload = client.initiateMultipartUpload(new InitiateMultipartUploadRequest(bucket, target, meta)).getUploadId();
        long partSize = 64L * 1024 * 1024;
        try {
            List<PartETag> parts = new ArrayList<>();
            for (long offset = 0; offset < size; offset += partSize) {
                UploadPartCopyRequest part = new UploadPartCopyRequest();
                part.setBucketName(bucket);
                part.setKey(target);
                part.setUploadId(upload);
                part.setSourceBucketName(bucket);
                part.setSourceKey(source);
                part.setBeginIndex(offset);
                part.setPartSize(Math.min(partSize, size - offset));
                part.setPartNumber(parts.size() + 1);
                part.setMatchingETagConstraints(List.of(sourceMeta.getETag()));
                parts.add(client.uploadPartCopy(part).getPartETag());
            }
            // 桶是公共读：ACL 要在完成分片时设，初始化时设的不生效
            CompleteMultipartUploadRequest complete = new CompleteMultipartUploadRequest(bucket, target, upload, parts);
            complete.setObjectACL(CannedAccessControlList.Private);
            client.completeMultipartUpload(complete);
        } catch (RuntimeException e) {
            client.abortMultipartUpload(new AbortMultipartUploadRequest(bucket, target, upload));
            throw e;
        }
    }

    /**
     * oss文件复制
     *
     * @param sourceKey      源文件 源Object的完整路径。Object完整路径中不能包含Bucket名称。
     * @param targetFilePath 复制后文件
     * @return 文件地址
     */
    public static String copyObject(String sourceKey, String targetFilePath) {
        // client实例
        OSS client = getOss();
        // 填写源Bucket名称。
        String sourceBucketName = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        // 填写与源Bucket处于同一地域的目标Bucket名称。
        String destinationBucketName = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        // 填写目标Object的完整路径。Object完整路径中不能包含Bucket名称。

        try {
            // 创建CopyObjectRequest对象。
            CopyObjectRequest copyObjectRequest = new CopyObjectRequest(sourceBucketName, sourceKey, destinationBucketName, targetFilePath);

            // 设置新的文件元信息。
            ObjectMetadata meta = new ObjectMetadata();
            String contentType = ContentTypeUtils.getContentType(targetFilePath);
            meta.setContentType(contentType);
            // 指定CopyObject操作时是否覆盖同名目标Object。此处设置为false，表示可以覆盖同名Object。
            meta.setHeader("x-oss-forbid-overwrite", "false");
            // 指定设置目标Object元信息的方式。此处设置为COPY，表示复制源Object的元数据到目标Object。
            meta.setHeader(OSSHeaders.COPY_OBJECT_METADATA_DIRECTIVE, "REPLACE");
            // 指定OSS创建目标Object时的访问权限，此处设置为Private，表示只有Object的拥有者和授权用户有该Object的读写权限，其他用户没有权限操作该Object。
            meta.setHeader(OSSHeaders.OSS_OBJECT_ACL, CannedAccessControlList.PublicRead);
            // 指定Object的存储类型。此处设置为Standard，表示标准存储类型。
            meta.setHeader(OSSHeaders.OSS_STORAGE_CLASS, StorageClass.Standard);
            // 设置拷贝对象元数据信息
            copyObjectRequest.setNewObjectMetadata(meta);

            // 复制文件。
            CopyObjectResult result = client.copyObject(copyObjectRequest);
//            log.info("ETag: " + result.getETag() + " LastModified: " + result.getLastModified());
//            return URLDecoder.decode(result.getResponse().getUri(), "UTF-8");
            return getOssFilePath(targetFilePath);
        } catch (Exception e) {
            log.error("oss file copy exception", e);
            throw new ServiceException(FileErrorCode.OSS_FILE_REPLICATION_EXCEPTION);
        }
    }


    /**
     * oss文件重命名
     *
     * @param sourceObjectName      原文件名
     * @param destinationObjectName 重名后文件名
     */
    public static void renameObject(String sourceObjectName, String destinationObjectName) {
        // 由于OSS不支持文件重命名，这里采用复制文件再删除原文件的方式实现重命名
        copyObject(sourceObjectName, destinationObjectName);
        deleteObjects(Lists.newArrayList(sourceObjectName));
    }


    /**
     * 将历史源对象写入本地临时文件并核对响应长度，避免整文件驻留内存。
     *
     * @param key 原始 OSS Key，不能先清洗或 URL 编码
     * @param target 本地临时文件
     * @throws IOException 下载或临时文件写入失败
     * @throws ServiceException 对象超出 512MiB 或内容长度异常
     */
    public static void downloadHistorySource(String key, Path target) throws IOException {
        long maxBytes = 512L * 1024 * 1024;
        try (OSSObject object = getOss().getObject(FileConfig.OSS_DEFAULT_BUCKET_NAME, key);
             InputStream input = object.getObjectContent();
             OutputStream output = Files.newOutputStream(target)) {
            long expected = object.getObjectMetadata().getContentLength();
            if (expected > maxBytes) {
                throw new ServiceException(FileErrorCode.FILE_SIZE_TOO_LARGE);
            }
            long actual = 0;
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                actual += count;
                if (actual > maxBytes) {
                    throw new ServiceException(FileErrorCode.FILE_SIZE_TOO_LARGE);
                }
                output.write(buffer, 0, count);
            }
            if (actual != expected) {
                throw new ServiceException(FileErrorCode.FILE_REPAIR_CONTENT_MISMATCH);
            }
        }
    }

    /**
     * 写入原目录内的安全文件名并验真，不覆盖已有对象，保留源对象及其访问权限。
     *
     * @param sourceKey 原始对象 Key
     * @param targetKey 原目录内的新 Key
     * @param source 已下载并验证的源文件
     * @param md5 源文件完整 MD5
     * @throws IOException 副本读取失败
     * @throws ServiceException 副本内容与源文件不一致
     */
    public static void putHistoryRepairObject(String sourceKey, String targetKey, File source, String md5) throws IOException {
        OSS client = getOss();
        String bucket = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(ContentTypeUtils.getContentType(targetKey));
        metadata.setObjectAcl(CannedAccessControlList.parse(client.getObjectAcl(bucket, sourceKey).getPermission().toString()));
        PutObjectRequest request = new PutObjectRequest(bucket, targetKey, source, metadata);
        request.addHeader("x-oss-forbid-overwrite", "true");
        try {
            client.putObject(request);
        } catch (OSSException exception) {
            // 重试已有副本时仍需验真，不允许覆盖不同内容。
            if (!"FileAlreadyExists".equals(exception.getErrorCode())) {
                throw exception;
            }
        }
        try (OSSObject object = client.getObject(bucket, targetKey);
             InputStream input = object.getObjectContent()) {
            if (object.getObjectMetadata().getContentLength() != source.length() || !md5.equals(DigestUtil.md5Hex(input))) {
                throw new ServiceException(FileErrorCode.FILE_REPAIR_CONTENT_MISMATCH);
            }
        }
    }

    public static String doUpload(InputStream fileInputStream, String fileFinalPath) {
        OSS client = getOss();
        // 创建PutObjectRequest对象。
        PutObjectRequest putObjectRequest = new PutObjectRequest(FileConfig.OSS_DEFAULT_BUCKET_NAME, fileFinalPath, fileInputStream);
        // 创建PutObject请求。
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentType(ContentTypeUtils.getContentType(fileFinalPath));
        putObjectRequest.setMetadata(meta);
        client.putObject(putObjectRequest);
        return getOssFilePath(fileFinalPath);
    }

    public static String doUpload(InputStream fileInputStream, String fileFinalPath, String contentType) {
        if (CharSequenceUtil.isBlank(contentType)) {
            return doUpload(fileInputStream, fileFinalPath);
        }
        OSS client = getOss();
        PutObjectRequest putObjectRequest = new PutObjectRequest(FileConfig.OSS_DEFAULT_BUCKET_NAME, fileFinalPath, fileInputStream);
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentType(contentType);
        putObjectRequest.setMetadata(meta);
        client.putObject(putObjectRequest);
        return getOssFilePath(fileFinalPath);
    }


    /**
     * 文件内网获得文件流
     *
     * @param filePath 要上传的文件
     * @return 文件地址
     */
    public static InputStream loadOssInputSteams(String filePath) throws Exception {
        OSS client = getInternalClient();
        ByteArrayOutputStream baos = null;
        try {
            OSSObject ossObject = client.getObject(FileConfig.OSS_DEFAULT_BUCKET_NAME, filePath);
            try (InputStream input = ossObject.getObjectContent()) {
                baos = cloneInputStream(input);
                if (null == baos) {
                    return null;
                }
                return new ByteArrayInputStream(baos.toByteArray());
            }
        } catch (Exception e) {
            log.error("OSS.loadOssInputSteams error", e);
            throw e;
        } finally {
            if (baos != null) {
                baos.close();
            }
        }
    }

    private static ByteArrayOutputStream cloneInputStream(InputStream input) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = input.read(buffer)) > -1) {
                baos.write(buffer, 0, len);
            }
            baos.flush();
            return baos;
        } catch (IOException e) {
            log.error("cloneInputStream {} ", e.getMessage());
            return null;
        }
    }


    /**
     * 封装sysFile对象
     *
     * @param ossFinalPath     文件存储相对路径
     * @param originalFilename 原文件名称
     * @param fileKey          文件名
     */
    private static SysFile createSysFile(InputStream inputStream, String md5Code, String ossFinalPath, String originalFilename, long fileKey) {
        String filePath = getOssFilePath(ossFinalPath);
        SysFile sysFile = new SysFile();
        sysFile.setFileId(fileKey);
        sysFile.setFilePath(filePath);
        sysFile.setMd5Code(md5Code);
        sysFile.setFileSourceType(FileConstant.FILE_OSS);
        sysFile.setFileStoragePath(ossFinalPath);
        sysFile.setFileRealName(originalFilename);
        sysFile.setFileExt(FileUtil.getSuffix(originalFilename));
        try {
            sysFile.setFileSize(FileUtil.readableFileSize(inputStream.available()));
            sysFile.setFileBytes(FileByteSizeConvert.parse(sysFile.getFileSize()));
        } catch (Exception ignore) {
            log.error("createSysFile file size error");
        }
        return sysFile;
    }

    /**
     * 获取OSS文件上传地址
     *
     * @param formatFileName 文件名称
     * @return 文件存储全路径
     */
    @NotNull
    public static String getOssFilePath(String formatFileName) {
        return FileStorageNameUtil.buildUrl(FileConfig.OSS_EXTERNAL_NET, formatFileName);
    }


    /**
     * 判断文件是否存在
     *
     * @param key 文件key
     * @return true or false
     */
    public static boolean exist(String key) {
        OSS client = getInternalClient();
        String bucketName = FileConfig.OSS_DEFAULT_BUCKET_NAME;
        try {
            while (key.startsWith("/")) {
                key = key.substring(1);
            }
            return client.doesObjectExist(bucketName, key);
        } catch (OSSException oe) {
            log.error("Error Message: " + oe.getErrorCode());
            log.error("Error Code:       " + oe.getErrorCode());
            log.error("Request ID:      " + oe.getRequestId());
            log.error("Host ID:           " + oe.getHostId());
            throw oe;
        } catch (ClientException ce) {
            log.error("Error Message: " + ce.getMessage());
            throw ce;
        }
    }

    private OssUtil() {
    }
}


